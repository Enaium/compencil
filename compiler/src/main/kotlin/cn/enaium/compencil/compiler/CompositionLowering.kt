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
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.*
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.declarations.*
import org.jetbrains.kotlin.ir.expressions.*
import org.jetbrains.kotlin.ir.expressions.impl.IrFunctionExpressionImpl
import org.jetbrains.kotlin.ir.symbols.IrReturnTargetSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.util.*
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames

private val runtime = FqName("cn.enaium.compencil.runtime")
private val composable = runtime.child(Name.identifier("Composable"))
private val scalarTypes = setOf("Boolean", "Byte", "Short", "Char", "Int", "Long", "Float", "Double", "String")
    .mapTo(HashSet()) { FqName("kotlin.$it") }

private object Diagnostics : BaseDiagnosticRendererFactory() {
    val invalidCall = KtSourcelessDiagnosticFactory("COMPENCIL_ILLEGAL_COMPOSABLE_CALL", Severity.ERROR, this)
    override val MAP by KtDiagnosticFactoryToRendererMap("Compencil") { it.put(invalidCall, "{0}") }
}

internal class CompositionLowering : IrGenerationExtension {
    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        for (file in moduleFragment.files) {
            val finder = pluginContext.finderForSource(file)
            val composer = finder.findClass(ClassId(runtime, Name.identifier("Composer"))) ?: continue
            val current = finder.findProperties(CallableId(runtime, Name.identifier("currentComposer")))
                .single().owner.getter!!.symbol
            file.transform(GroupCalls(pluginContext, composer.owner, current), null)
        }
    }
}

private class GroupCalls(
    private val context: IrPluginContext,
    composer: IrClass,
    private val current: IrSimpleFunctionSymbol,
) : IrElementTransformerVoidWithContext() {
    private val composerType = composer.defaultType
    private val canRestart = composer.properties.single { it.name.asString() == "canRestartCalls" }.getter!!.symbol
    private val restart = composer.functions.single { it.name.asString() == "restartCall" }
    private val start = composer.functions.single { it.name.asString() == "startCallGroup" }.symbol
    private val movableStart = composer.functions.single { it.name.asString() == "startMovableCallGroup" }.symbol
    private val end = composer.functions.single { it.name.asString() == "endCallGroup" }.symbol
    private val composability = HashMap<IrFunction, Boolean>()
    private val composableLambdas = mutableSetOf<IrFunction>()
    private val inlineLambdas = mutableSetOf<IrFunction>()
    private val inferredComposableValues = mutableSetOf<IrValueDeclaration>()
    private val returnTargets = mutableMapOf<IrReturnTargetSymbol, IrReturnTargetSymbol>()
    private var allowed = false
    private var composerParameter: IrValueParameter? = null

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

    private fun diagnose(element: IrElement, message: String) {
        val entry = currentFile.fileEntry
        val line = entry.getLineNumber(element.startOffset) + 1
        val column = entry.getColumnNumber(element.startOffset) + 1
        val location = CompilerMessageLocation.create(entry.name, line, column, null)
        context.diagnosticReporter.report(Diagnostics.invalidCall, message, location)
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
        if (declaration.type.hasAnnotation(composable)) markLambda(declaration.initializer, composableLambdas)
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
        if (expression.symbol.owner.type.hasAnnotation(composable)) markLambda(expression.value, composableLambdas)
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
        allowed = inline || composableLambdas.remove(declaration) || declaration.isComposable()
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
        if (implementation != null) {
            returnTargets.remove(declaration.symbol)
            implementation.body = declaration.body
            implementation.body!!.patchDeclarationParents(implementation)
            val builder = DeclarationIrBuilder(context, declaration.symbol, declaration.startOffset, declaration.endOffset)
            declaration.body = builder.irBlockBody {
                +implementation
                val active = irTemporary(irCall(current), "composer")
                val direct = irCall(implementation.symbol).apply { arguments[0] = irGet(active) }
                val eligible = declaration.parent is IrFile && declaration.typeParameters.isEmpty() &&
                    declaration.returnType == context.irBuiltIns.unitType &&
                    declaration.parameters.all { it.type.classFqName in scalarTypes }
                +irReturn(if (eligible) {
                    val call = irCall(restart.symbol).apply {
                        arguments[0] = irGet(active)
                        arguments[1] = irString("${declaration.fqNameWhenAvailable}@${declaration.startOffset}")
                        arguments[2] = irVararg(context.irBuiltIns.anyNType, declaration.parameters.map { irGet(it) })
                        arguments[3] = restartLambda(declaration, implementation)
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

    override fun visitCall(expression: IrCall): IrExpression {
        super.visitCall(expression)
        val target = expression.symbol.owner
        val compositionCall = target.isComposable() || target.name.asString() == "invoke" &&
            expression.arguments.firstOrNull().isComposableValue()
        if (!compositionCall) return expression
        val entry = currentFile.fileEntry
        if (!allowed) {
            diagnose(expression, "@Composable call to ${target.name} requires a @Composable context")
            return expression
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
