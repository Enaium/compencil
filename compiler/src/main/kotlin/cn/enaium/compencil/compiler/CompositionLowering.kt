/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

@file:OptIn(org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI::class)

package cn.enaium.compencil.compiler

import org.jetbrains.kotlin.backend.common.IrElementTransformerVoidWithContext
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageLocation
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtSourcelessDiagnosticFactory
import org.jetbrains.kotlin.diagnostics.Severity
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.builders.*
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.declarations.*
import org.jetbrains.kotlin.ir.expressions.*
import org.jetbrains.kotlin.ir.expressions.impl.IrFunctionExpressionImpl
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrReturnTargetSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.symbols.IrValueSymbol
import org.jetbrains.kotlin.ir.types.*
import org.jetbrains.kotlin.ir.util.*
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames

private val runtime = FqName("cn.enaium.compencil.runtime")
private val composable = runtime.child(Name.identifier("Composable"))
private val stableAnnotation = runtime.child(Name.identifier("Stable"))
private val immutableAnnotation = runtime.child(Name.identifier("Immutable"))
private val stableMarkerAnnotation = runtime.child(Name.identifier("StableMarker"))
private val readOnlyComposable = runtime.child(Name.identifier("ReadOnlyComposable"))
private val nonRestartableComposable = runtime.child(Name.identifier("NonRestartableComposable"))
private val scalarTypes = setOf("Boolean", "Byte", "Short", "Char", "Int", "Long", "Float", "Double", "String", "UInt", "ULong", "UShort", "UByte")
    .mapTo(HashSet()) { FqName("kotlin.$it") }
private val stableBuiltins = scalarTypes + setOf(FqName("kotlin.Unit"), FqName("kotlin.Nothing"))
private val stableFrameworkTypes = setOf(
    FqName("cn.enaium.compencil.ui.Modifier"),
    FqName("cn.enaium.compencil.ui.HorizontalArrangement"),
    FqName("cn.enaium.compencil.ui.VerticalArrangement"),
    FqName("cn.enaium.compencil.geometry.Dp"),
    FqName("cn.enaium.compencil.geometry.Sp"),
    FqName("cn.enaium.compencil.geometry.Size"),
    FqName("cn.enaium.compencil.geometry.DpSize"),
    FqName("cn.enaium.compencil.geometry.IntSize"),
    FqName("cn.enaium.compencil.geometry.Insets"),
    FqName("cn.enaium.compencil.geometry.InsetsPx"),
    FqName("cn.enaium.compencil.graphics.Shape"),
    FqName("cn.enaium.compencil.graphics.Brush"),
    FqName("cn.enaium.compencil.graphics.text.TextStyle"),
    FqName("cn.enaium.compencil.graphics.text.FontFamily"),
    FqName("cn.enaium.compencil.graphics.text.Font"),
    FqName("cn.enaium.compencil.graphics.text.AnnotatedString"),
    FqName("cn.enaium.compencil.graphics.ImageVector"),
    FqName("cn.enaium.compencil.graphics.ImageBitmap"),
    FqName("cn.enaium.compencil.ui.Painter"),
    FqName("cn.enaium.compencil.foundation.LazyListState"),
    FqName("cn.enaium.compencil.foundation.LazyGridState"),
    FqName("cn.enaium.compencil.foundation.ScrollState"),
    FqName("cn.enaium.compencil.foundation.LazyLayoutCacheWindow"),
    FqName("cn.enaium.compencil.foundation.GridCells"),
    FqName("cn.enaium.compencil.foundation.StaggeredGridCells"),
    FqName("cn.enaium.compencil.foundation.FlowRowOverflow"),
    FqName("cn.enaium.compencil.foundation.FlowColumnOverflow"),
    FqName("cn.enaium.compencil.ui.Alignment"),
    FqName("cn.enaium.compencil.ui.ContentScale"),
    FqName("cn.enaium.compencil.runtime.State"),
    FqName("cn.enaium.compencil.runtime.MutableState"),
)
private val stableCollectionTypes = setOf(
    FqName("kotlin.collections.List"),
    FqName("kotlin.collections.Set"),
    FqName("kotlin.collections.Map"),
    FqName("kotlin.Pair"),
    FqName("kotlin.Triple"),
)

private object Diagnostics : BaseDiagnosticRendererFactory() {
    val invalidCall = KtSourcelessDiagnosticFactory("COMPENCIL_ILLEGAL_COMPOSABLE_CALL", Severity.ERROR, this)
    val readOnlyCall = KtSourcelessDiagnosticFactory("COMPENCIL_ILLEGAL_READONLY_CALL", Severity.ERROR, this)
    override val MAP by KtDiagnosticFactoryToRendererMap("Compencil") { map ->
        map.put(invalidCall, "{0}")
        map.put(readOnlyCall, "{0}")
    }
}

internal class CompositionLowering : IrGenerationExtension {
    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        val rememberLambda = pluginContext.referenceFunctions(
            CallableId(runtime, Name.identifier("rememberComposableLambda")),
        ).firstOrNull { it.owner.typeParameters.size == 1 }
        val sealedSubclasses = collectSealedSubclasses(moduleFragment.files)
        for (file in moduleFragment.files) {
            val finder = pluginContext.finderForSource(file)
            val composer = finder.findClass(ClassId(runtime, Name.identifier("Composer"))) ?: continue
            val current = finder.findProperties(CallableId(runtime, Name.identifier("currentComposer")))
                .single().owner.getter!!.symbol
            file.transform(
                GroupCalls(pluginContext, composer.owner, current, rememberLambda, sealedSubclasses),
                null,
            )
        }
    }
}

private fun collectSealedSubclasses(files: List<IrFile>): Map<IrClassSymbol, List<IrClass>> {
    val result = HashMap<IrClassSymbol, MutableList<IrClass>>()
    fun visit(declaration: IrDeclaration) {
        if (declaration !is IrClass) return
        for (superType in declaration.superTypes) {
            val symbol = superType.classOrNull ?: continue
            result.getOrPut(symbol) { ArrayList() }.add(declaration)
        }
        declaration.declarations.forEach(::visit)
    }
    for (file in files) file.declarations.forEach(::visit)
    return result
}

private class GroupCalls(
    private val context: IrPluginContext,
    composer: IrClass,
    private val current: IrSimpleFunctionSymbol,
    private val rememberLambda: IrSimpleFunctionSymbol?,
    private val sealedSubclasses: Map<IrClassSymbol, List<IrClass>>,
) : IrElementTransformerVoidWithContext() {
    private val composerType = composer.defaultType
    private val canRestart = composer.properties.single { it.name.asString() == "canRestartCalls" }.getter!!.symbol
    private val inputMatchingRestart = composer.functions.firstOrNull {
        it.name.asString() == "restartCallWithInputMatching" &&
            it.parameters.count { parameter -> parameter.kind == IrParameterKind.Regular } == 4
    }
    private val restart = inputMatchingRestart
        ?: composer.functions.firstOrNull {
            it.name.asString() == "restartCall" &&
                it.parameters.count { parameter -> parameter.kind == IrParameterKind.Regular } == 3
        }
        ?: error("Compencil runtime exposes no compatible restartCall compiler entry point")
    private val start = composer.functions.single { it.name.asString() == "startCallGroup" }.symbol
    private val movableStart = composer.functions.single { it.name.asString() == "startMovableCallGroup" }.symbol
    private val end = composer.functions.single { it.name.asString() == "endCallGroup" }.symbol
    private val composability = HashMap<IrFunction, Boolean>()
    private val composableLambdas = mutableSetOf<IrFunction>()
    private val inlineLambdas = mutableSetOf<IrFunction>()
    private val inferredComposableValues = mutableSetOf<IrValueDeclaration>()
    private val returnTargets = mutableMapOf<IrReturnTargetSymbol, IrReturnTargetSymbol>()
    private val readOnlyFunctions = ArrayList<Boolean>(4)
    private var allowed = false
    private var composerParameter: IrValueParameter? = null

    private val currentReadOnly: Boolean get() = readOnlyFunctions.lastOrNull() ?: false

    private fun IrFunction.isComposable(): Boolean = composability.getOrPut(this) {
        hasAnnotation(composable) || this is IrSimpleFunction &&
            (correspondingPropertySymbol?.owner?.hasAnnotation(composable) == true ||
                overriddenSymbols.any { it.owner.isComposable() })
    }

    private fun IrExpression?.isComposableValue(): Boolean {
        if (this == null) return false
        if (type.hasAnnotation(composable)) return true
        return when (this) {
            is IrGetValue -> symbol.owner in inferredComposableValues || symbol.owner.type.hasAnnotation(composable)
            is IrFunctionReference -> symbol.owner.isComposable()
            is IrRichFunctionReference -> reflectionTargetSymbol?.owner?.isComposable() == true
            is IrFunctionExpression -> function.isComposable()
            is IrTypeOperatorCall -> argument.isComposableValue()
            is IrBlock -> (statements.lastOrNull() as? IrExpression).isComposableValue()
            is IrWhen -> branches.any { it.result.isComposableValue() }
            else -> false
        }
    }

    private fun diagnose(element: IrElement, message: String, readOnly: Boolean = false) {
        val entry = currentFile.fileEntry
        val line = entry.getLineNumber(element.startOffset) + 1
        val column = entry.getColumnNumber(element.startOffset) + 1
        val location = CompilerMessageLocation.create(entry.name, line, column, null)
        context.diagnosticReporter.report(
            if (readOnly) Diagnostics.readOnlyCall else Diagnostics.invalidCall,
            message,
            location,
        )
    }

    // Lambda IR does not always carry the annotation on its expression type. Use the
    // expected parameter/variable/return type, including across a binary boundary.
    private fun markLambda(value: IrExpression?, set: MutableSet<IrFunction>) {
        when (value) {
            is IrFunctionExpression -> set.add(value.function)
            is IrRichFunctionReference -> set.add(value.invokeFunction)
            is IrBlock -> markLambda(value.statements.lastOrNull() as? IrExpression, set)
            is IrTypeOperatorCall -> markLambda(value.argument, set)
            is IrWhen -> value.branches.forEach { markLambda(it.result, set) }
        }
    }

    private fun IrType.isStable(): Boolean = isStableType(this, emptyMap(), HashSet(), 0)

    private fun IrDeclaration.hasStabilityAnnotation(): Boolean {
        if (hasAnnotation(stableAnnotation) || hasAnnotation(immutableAnnotation)) return true
        for (annotation in annotations) {
            val marker = annotation.symbol.owner
            if (marker.hasAnnotation(stableMarkerAnnotation)) return true
        }
        return false
    }

    private fun IrType.hasStabilityAnnotation(): Boolean {
        if (hasAnnotation(stableAnnotation) || hasAnnotation(immutableAnnotation)) return true
        val annotations = (this as? IrSimpleType)?.annotations ?: return false
        for (annotation in annotations) {
            val marker = annotation.symbol.owner
            if (marker.hasAnnotation(stableMarkerAnnotation)) return true
        }
        return false
    }

    private fun isStableType(
        type: IrType,
        substitutions: Map<IrTypeParameterSymbol, IrType>,
        visiting: MutableSet<IrClassSymbol>,
        depth: Int,
    ): Boolean {
        if (depth > 12) return false
        if (type.hasStabilityAnnotation()) return true
        val simple = type as? IrSimpleType ?: return false
        val classifier = simple.classifier
        if (classifier is IrTypeParameterSymbol) {
            val mapped = substitutions[classifier] ?: return false
            return isStableType(mapped, substitutions, visiting, depth + 1)
        }
        val classSymbol = classifier as? IrClassSymbol ?: return false
        val fqName = classSymbol.owner.fqNameWhenAvailable
        if (fqName == FqName("kotlin.Any")) return false
        if (fqName in stableBuiltins || fqName in stableFrameworkTypes) return true
        val fqString = fqName?.asString()
        if (type.isFunctionOrKFunction() || fqString?.startsWith("kotlin.Function") == true ||
            fqString?.startsWith("kotlin.coroutines.SuspendFunction") == true
        ) {
            // Callback lambdas are compared by reference in restart inputs and are
            // memoized by capture keys at composable call sites, so they are safe
            // skip inputs just like composable lambdas.
            return true
        }
        if (fqName in stableCollectionTypes) {
            return simple.arguments.all { argument ->
                val argumentType = argument.typeOrNull ?: return false
                isStableType(argumentType, substitutions, visiting, depth + 1)
            }
        }
        if (simple.arguments.any { it is IrStarProjection }) return false
        val declaration = classSymbol.owner
        if (declaration.hasStabilityAnnotation()) return true
        if (declaration.modality == Modality.SEALED) {
            if (simple.arguments.isNotEmpty()) return false
            val subclasses = sealedSubclasses[classSymbol].orEmpty()
            if (subclasses.isEmpty()) return false
            if (!visiting.add(classSymbol)) return false
            try {
                for (subclass in subclasses) {
                    if (subclass.kind != ClassKind.CLASS && subclass.kind != ClassKind.OBJECT) return false
                    if (!subclass.isObject && subclass.modality != Modality.FINAL) return false
                    if (subclass.typeParameters.isNotEmpty()) return false
                    if (!isStableType(subclass.defaultType, substitutions, visiting, depth + 1)) return false
                }
                return true
            } finally {
                visiting.remove(classSymbol)
            }
        }
        if (declaration.kind == ClassKind.INTERFACE || declaration.kind == ClassKind.ANNOTATION_CLASS) return false
        val isEnum = declaration.isEnumClass
        if (declaration.kind != ClassKind.CLASS && declaration.kind != ClassKind.OBJECT && !isEnum) return false
        if (!isEnum && declaration.modality != Modality.FINAL) return false
        if (!visiting.add(classSymbol)) return false
        try {
            val classSubstitutions = HashMap<IrTypeParameterSymbol, IrType>(substitutions)
            declaration.typeParameters.forEachIndexed { index, parameter ->
                val argument = simple.arguments.getOrNull(index)?.typeOrNull ?: return false
                classSubstitutions[parameter.symbol] = argument
            }
            if (declaration.isValue) {
                val constructor = declaration.primaryConstructor ?: return false
                val propertyType = constructor.parameters.firstOrNull()?.type ?: return false
                return isStableType(propertyType, classSubstitutions, visiting, depth + 1)
            }
            val properties = declaration.declarations.filterIsInstance<IrProperty>()
            // Computed getters, delegated properties, and mutable properties can change
            // without the receiver changing, so they cannot take part in skip inputs.
            if (properties.any { it.isVar }) return false
            if (properties.any { it.backingField == null && !it.isConst }) return false
            val stored = properties.filter { it.backingField != null || it.isConst }
            for (property in stored) {
                val propertyType = property.backingField?.type ?: property.getter?.returnType ?: return false
                if (!isStableType(propertyType, classSubstitutions, visiting, depth + 1)) return false
            }
            // Inherited state from class supertypes participates in equality.
            for (superType in declaration.superTypes) {
                val superClass = superType.classOrNull?.owner ?: continue
                if (superClass.fqNameWhenAvailable == FqName("kotlin.Any")) continue
                if (superClass.kind != ClassKind.CLASS) continue
                if (!isStableType(superType, classSubstitutions, visiting, depth + 1)) return false
            }
            return true
        } finally {
            visiting.remove(classSymbol)
        }
    }

    private fun isRestartable(declaration: IrFunction): Boolean {
        if (declaration.returnType != context.irBuiltIns.unitType) return false
        if (declaration.isSuspend || declaration.isInline || declaration.body == null) return false
        if (declaration !is IrSimpleFunction || declaration.origin == IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA) return false
        if (declaration.hasAnnotation(readOnlyComposable) || declaration.hasAnnotation(nonRestartableComposable)) return false
        if (declaration.parent !is IrFile && declaration.parent !is IrClass) return false
        return inputMatchingRestart != null || declaration.parameters.all { it.type.isStable() }
    }

    private fun isReadOnly(declaration: IrFunction): Boolean =
        declaration.hasAnnotation(readOnlyComposable)

    override fun visitFunctionAccess(expression: IrFunctionAccessExpression): IrExpression {
        val callee = expression.symbol.owner
        for (parameter in callee.parameters) {
            val argument = expression.arguments[parameter.indexInParameters] ?: continue
            if (parameter.type.hasAnnotation(composable)) {
                markLambda(argument, composableLambdas)
            } else if (allowed && callee.isInline && !parameter.isNoinline && !parameter.isCrossinline) {
                markLambda(argument, inlineLambdas)
            } else if (parameter.kind == IrParameterKind.Regular && parameter.type.isFunctionOrKFunction() &&
                argument.isComposableValue()) {
                diagnose(argument, "Passing a @Composable callback to ${callee.name} requires a @Composable function type")
            }
        }
        return super.visitFunctionAccess(expression)
    }

    override fun visitFunctionExpression(expression: IrFunctionExpression): IrExpression {
        if (expression.type.hasAnnotation(composable)) composableLambdas.add(expression.function)
        return super.visitFunctionExpression(expression)
    }

    override fun visitVariable(declaration: IrVariable): IrStatement {
        if (declaration.type.hasAnnotation(composable)) {
            markLambda(declaration.initializer, composableLambdas)
        } else if (declaration.type.isFunctionOrKFunction() && declaration.initializer.isComposableValue()) {
            declaration.initializer?.let {
                diagnose(it, "Storing a @Composable callback in ${declaration.name} requires a @Composable function type")
            }
        }
        if (declaration.initializer.isComposableValue()) inferredComposableValues.add(declaration)
        return super.visitVariable(declaration)
    }

    override fun visitFieldNew(declaration: IrField): IrStatement {
        if (declaration.type.hasAnnotation(composable)) markLambda(declaration.initializer?.expression, composableLambdas)
        return super.visitFieldNew(declaration)
    }

    override fun visitValueParameterNew(declaration: IrValueParameter): IrStatement {
        if (declaration.type.hasAnnotation(composable)) markLambda(declaration.defaultValue?.expression, composableLambdas)
        val previous = composerParameter
        composerParameter = null // Defaults execute before the implementation receives its Composer.
        val result = super.visitValueParameterNew(declaration)
        composerParameter = previous
        return result
    }

    override fun visitSetValue(expression: IrSetValue): IrExpression {
        if (expression.symbol.owner.type.hasAnnotation(composable)) {
            markLambda(expression.value, composableLambdas)
        } else if (expression.symbol.owner.type.isFunctionOrKFunction() && expression.value.isComposableValue()) {
            diagnose(expression.value, "Storing a @Composable callback in ${expression.symbol.owner.name} requires a @Composable function type")
        }
        if (expression.value.isComposableValue()) inferredComposableValues.add(expression.symbol.owner)
        return super.visitSetValue(expression)
    }

    override fun visitReturn(expression: IrReturn): IrExpression {
        val target = expression.returnTargetSymbol.owner as? IrFunction
        if (target?.returnType?.hasAnnotation(composable) == true) markLambda(expression.value, composableLambdas)
        else if (target?.returnType?.isFunctionOrKFunction() == true && expression.value.isComposableValue()) {
            diagnose(expression.value, "Returning a @Composable callback requires a @Composable function type")
        }
        returnTargets[expression.returnTargetSymbol]?.let { expression.returnTargetSymbol = it }
        return super.visitReturn(expression)
    }

    override fun visitFunctionNew(declaration: IrFunction): IrStatement {
        val previousAllowed = allowed
        val previousComposer = composerParameter
        val inline = inlineLambdas.remove(declaration)
        val readOnly = isReadOnly(declaration) || (inline && currentReadOnly)
        allowed = inline || composableLambdas.remove(declaration) || declaration.isComposable()
        readOnlyFunctions.add(readOnly)
        if (allowed && declaration is IrSimpleFunction && declaration.isSuspend) {
            diagnose(declaration, "A @Composable body cannot suspend during a composition pass")
        }
        // Keep exported signatures, virtual dispatch, default arguments and function
        // references intact. The local implementation captures the source parameters
        // and takes a real hidden Composer. Inline bodies keep their return targets.
        val implementation = if (allowed && !inline && declaration is IrSimpleFunction &&
            !declaration.isInline && !declaration.isSuspend && declaration.body != null &&
            declaration.origin != IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA) {
            context.irFactory.buildFun {
                name = Name.identifier("composedBody")
                visibility = DescriptorVisibilities.LOCAL
                returnType = declaration.returnType
                startOffset = declaration.startOffset
                endOffset = declaration.endOffset
            }.apply { parent = declaration }
        } else null
        composerParameter = implementation?.addValueParameter("composer", composerType) ?: previousComposer.takeIf { inline }
        if (implementation != null) returnTargets[declaration.symbol] = implementation.symbol
        super.visitFunctionNew(declaration)
        readOnlyFunctions.removeAt(readOnlyFunctions.lastIndex)
        if (implementation != null) {
            returnTargets.remove(declaration.symbol)
            implementation.body = declaration.body
            implementation.body!!.patchDeclarationParents(implementation)
            val builder = DeclarationIrBuilder(context, declaration.symbol, declaration.startOffset, declaration.endOffset)
            declaration.body = builder.irBlockBody {
                +implementation
                val active = irTemporary(irCall(current), "composer")
                val direct = irCall(implementation.symbol).apply { arguments[0] = irGet(active) }
                val eligible = declaration is IrSimpleFunction && isRestartable(declaration)
                +irReturn(if (eligible) {
                    val call = irCall(restart.symbol).apply {
                        arguments[0] = irGet(active)
                        arguments[1] = irString("${declaration.fqNameWhenAvailable}@${declaration.startOffset}")
                        arguments[2] = irVararg(context.irBuiltIns.anyNType, declaration.parameters.map { irGet(it) })
                        if (inputMatchingRestart != null) {
                            arguments[3] = irBoolean(declaration.parameters.all { it.type.isStable() })
                            arguments[4] = restartLambda(declaration, implementation)
                        } else {
                            arguments[3] = restartLambda(declaration, implementation)
                        }
                    }
                    irIfThenElse(declaration.returnType, irCall(canRestart).apply { arguments[0] = irGet(active) }, call, direct)
                } else direct)
            }
        }
        composerParameter = previousComposer
        allowed = previousAllowed
        return declaration
    }

    private fun restartLambda(parent: IrFunction, body: IrSimpleFunction): IrExpression {
        val function = context.irFactory.buildFun {
            name = SpecialNames.ANONYMOUS
            origin = IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA
            visibility = DescriptorVisibilities.LOCAL
            returnType = parent.returnType
            startOffset = parent.startOffset
            endOffset = parent.endOffset
        }.also { it.parent = parent }
        val active = function.addValueParameter("composer", composerType)
        val builder = DeclarationIrBuilder(context, function.symbol, parent.startOffset, parent.endOffset)
        function.body = builder.irBlockBody { +irReturn(irCall(body.symbol).apply { arguments[0] = irGet(active) }) }
        return IrFunctionExpressionImpl(parent.startOffset, parent.endOffset, restart.parameters.last().type,
            function, IrStatementOrigin.LAMBDA)
    }

    /** Memoizes direct @Composable lambda arguments by their captured values. */
    private fun memoizeComposableLambdas(expression: IrCall) {
        val helper = rememberLambda ?: return
        if (!allowed) return
        val callee = expression.symbol.owner
        if (callee.isInline) return
        val calleeName = callee.fqNameWhenAvailable
        if (calleeName == rememberLambda.owner.fqNameWhenAvailable) return
        val runtimeCall = calleeName?.asString()?.startsWith("cn.enaium.compencil.runtime.") == true
        val composableCallee = callee.isComposable()
        for (parameter in callee.parameters) {
            if (parameter.kind != IrParameterKind.Regular && parameter.kind != IrParameterKind.ExtensionReceiver) continue
            val composableParameter = parameter.type.hasAnnotation(composable)
            if (!composableParameter) {
                if (!parameter.type.isFunctionOrKFunction()) continue
                if (!composableCallee || runtimeCall) continue
            }
            val index = parameter.indexInParameters
            val argument = expression.arguments.getOrNull(index) ?: continue
            val lambda = unwrapLambda(argument) ?: continue
            val replacement = memoizeLambda(lambda, helper) ?: continue
            expression.arguments[index] = replacement
        }
    }

    private fun unwrapLambda(expression: IrExpression?): IrFunctionExpression? = when (expression) {
        is IrFunctionExpression -> expression
        is IrTypeOperatorCall -> unwrapLambda(expression.argument)
        is IrBlock -> (expression.statements.lastOrNull() as? IrExpression)?.let(::unwrapLambda)
        else -> null
    }

    private fun memoizeLambda(lambda: IrFunctionExpression, helper: IrSimpleFunctionSymbol): IrExpression? {
        val enclosing = currentScope?.scope?.scopeOwnerSymbol?.owner as? IrFunction ?: return null
        val locals = collectLocalSymbols(lambda.function)
        val captureResult = collectCaptures(lambda.function, locals)
        if (captureResult.opaque) return null
        val captures = captureResult.captures
        val lambdaType = lambda.type
        val creationFunction = context.irFactory.buildFun {
            name = SpecialNames.ANONYMOUS
            origin = IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA
            visibility = DescriptorVisibilities.LOCAL
            returnType = lambdaType
            startOffset = lambda.startOffset
            endOffset = lambda.endOffset
        }.also { it.parent = enclosing }
        val offset = lambda.startOffset
        val endOffset = lambda.endOffset
        lambda.function.parent = creationFunction
        val creationBuilder = DeclarationIrBuilder(context, creationFunction.symbol, offset, endOffset)
        creationFunction.body = creationBuilder.irBlockBody { +irReturn(lambda) }
        val creationType = context.irBuiltIns.functionN(0).typeWith(lambdaType)
        val creationLambda = IrFunctionExpressionImpl(offset, endOffset, creationType, creationFunction, IrStatementOrigin.LAMBDA)
        val builder = DeclarationIrBuilder(context, currentScope!!.scope.scopeOwnerSymbol, offset, endOffset)
        return builder.irBlock(resultType = lambdaType) {
            val call = irCall(helper.owner)
            call.typeArguments[0] = lambdaType
            call.arguments[0] = irVararg(context.irBuiltIns.anyNType, captures.map { irGet(it.owner.type, it) })
            call.arguments[1] = creationLambda
            +call
        }
    }

    private fun collectLocalSymbols(lambda: IrFunction): Set<IrValueSymbol> {
        val locals = HashSet<IrValueSymbol>()
        lambda.parameters.forEach { locals.add(it.symbol) }
        lambda.body?.acceptVoid(object : IrVisitorVoid() {
            override fun visitElement(element: IrElement) {
                element.acceptChildrenVoid(this)
            }

            override fun visitVariable(declaration: IrVariable) {
                locals.add(declaration.symbol)
                super.visitVariable(declaration)
            }

            override fun visitValueParameter(declaration: IrValueParameter) {
                locals.add(declaration.symbol)
                super.visitValueParameter(declaration)
            }

            override fun visitFunction(declaration: IrFunction) {
                declaration.parameters.forEach { locals.add(it.symbol) }
                declaration.body?.acceptVoid(this)
            }

            override fun visitFunctionExpression(expression: IrFunctionExpression) {
                expression.function.parameters.forEach { locals.add(it.symbol) }
                expression.function.body?.acceptVoid(this)
            }
        })
        return locals
    }

    private class CaptureResult(
        val captures: List<IrValueSymbol>,
        val opaque: Boolean,
    )

    private fun isOpaqueReference(declaration: IrDeclaration?, lambda: IrFunction): Boolean {
        if (declaration == null) return false
        var parent: IrDeclarationParent? = declaration.parent
        while (parent != null) {
            if (parent === lambda) return false
            if (parent is IrFunction) return true
            parent = (parent as? IrDeclaration)?.parent
        }
        return false
    }

    private fun collectCaptures(lambda: IrFunction, locals: Set<IrValueSymbol>): CaptureResult {
        val captures = LinkedHashSet<IrValueSymbol>()
        var opaque = false
        lambda.body?.acceptVoid(object : IrVisitorVoid() {
            override fun visitElement(element: IrElement) {
                element.acceptChildrenVoid(this)
            }

            override fun visitGetValue(expression: IrGetValue) {
                val symbol = expression.symbol
                val owner = symbol.owner
                if (symbol !in locals && owner is IrVariable && owner.isVar) {
                    // A mutable local is captured by reference through a box whose cell
                    // changes between recompositions. Reusing the lambda would mutate stale state.
                    opaque = true
                } else if (symbol !in locals && (owner is IrValueParameter || owner is IrVariable)) {
                    captures.add(symbol)
                }
                super.visitGetValue(expression)
            }

            override fun visitSetValue(expression: IrSetValue) {
                val symbol = expression.symbol
                if (symbol !in locals && symbol.owner is IrVariable) {
                    opaque = true
                }
                super.visitSetValue(expression)
            }

            // A lambda that calls a local function declared outside it transitively
            // captures that function's closure. Reproducing those captures reliably
            // is backend lowering work, so leave such lambdas unmemoized.
            override fun visitCall(expression: IrCall) {
                if (isOpaqueReference(expression.symbol.owner, lambda)) opaque = true
                super.visitCall(expression)
            }

            override fun visitConstructorCall(expression: IrConstructorCall) {
                if (isOpaqueReference(expression.symbol.owner, lambda)) opaque = true
                super.visitConstructorCall(expression)
            }

            override fun visitFunctionReference(expression: IrFunctionReference) {
                if (isOpaqueReference(expression.symbol.owner, lambda)) opaque = true
                super.visitFunctionReference(expression)
            }

            override fun visitFunctionExpression(expression: IrFunctionExpression) {
                expression.function.body?.acceptVoid(this)
            }
        })
        return CaptureResult(captures.toList(), opaque)
    }

    override fun visitCall(expression: IrCall): IrExpression {
        super.visitCall(expression)
        memoizeComposableLambdas(expression)
        val target = expression.symbol.owner
        val compositionCall = target.isComposable() || target.name.asString() == "invoke" &&
            expression.arguments.firstOrNull().isComposableValue()
        if (!compositionCall) return expression
        val entry = currentFile.fileEntry
        if (!allowed) {
            diagnose(expression, "@Composable call to ${target.name} requires a @Composable context")
            return expression
        }
        if (currentReadOnly && !target.hasAnnotation(readOnlyComposable)) {
            diagnose(
                expression,
                "@Composable call to ${target.name} inside a @ReadOnlyComposable function must also be @ReadOnlyComposable",
                readOnly = true,
            )
        }
        // An explicit movable key owns its identity across loop reordering.
        val fqName = target.fqNameWithoutFileClassesWhenAvailable?.asString()
        val groupStart = when (fqName) {
            "cn.enaium.compencil.runtime.key", "cn.enaium.compencil.ui.key" -> movableStart
            else -> start
        }
        val fileName = entry.name.substringAfterLast('/').substringAfterLast('\\')
        val site = "${currentFile.module.name}/${currentFile.packageFqName}/$fileName@${expression.startOffset}:${expression.endOffset}"
        val builder = DeclarationIrBuilder(context, currentScope!!.scope.scopeOwnerSymbol, expression.startOffset, expression.endOffset)
        return builder.irBlock(resultType = expression.type) {
            val active = composerParameter ?: irTemporary(irCall(current), "composer")
            +irCall(groupStart).apply {
                arguments[0] = irGet(active)
                arguments[1] = irString(site)
            }
            +irTry(expression.type, expression, emptyList(), irCall(end).apply { arguments[0] = irGet(active) })
        }
    }
}
