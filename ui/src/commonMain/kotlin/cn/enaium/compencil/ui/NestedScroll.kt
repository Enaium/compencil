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

package cn.enaium.compencil.ui

import cn.enaium.compencil.geometry.Offset

/** The input source that drives a nested scroll dispatch. */
enum class NestedScrollSource {
    Drag,
    Fling,
    Wheel,
}

/** A two-dimensional scroll velocity in pixels per second. */
data class Velocity(val x: Float = 0f, val y: Float = 0f) {
    companion object {
        val Zero: Velocity = Velocity()
    }
}

/**
 * A parent scroll participant. Pre-scroll callbacks consume available delta
 * before the child scrolls; post-scroll callbacks consume whatever remains.
 */
interface NestedScrollConnection {

    fun onPreScroll(available: Offset, source: NestedScrollSource): Offset = Offset.Zero

    fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = Offset.Zero

    suspend fun onPreFling(available: Velocity): Velocity = Velocity.Zero

    suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = Velocity.Zero
}

/**
 * Dispatches nested-scroll deltas from a child to its parent connection.
 *
 * The dispatcher is installed on a child's [Modifier.nestedScroll] call with
 * the same parent connection used by its ancestors; it forwards pre- and
 * post-scroll/fling phases to that connection.
 */
class NestedScrollDispatcher {

    private var connection: NestedScrollConnection? = null

    internal fun attach(connection: NestedScrollConnection) {
        this.connection = connection
    }

    fun dispatchPreScroll(available: Offset, source: NestedScrollSource): Offset =
        connection?.onPreScroll(available, source) ?: Offset.Zero

    fun dispatchPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = connection?.onPostScroll(consumed, available, source) ?: Offset.Zero

    suspend fun dispatchPreFling(available: Velocity): Velocity =
        connection?.onPreFling(available) ?: Velocity.Zero

    suspend fun dispatchPostFling(consumed: Velocity, available: Velocity): Velocity =
        connection?.onPostFling(consumed, available) ?: Velocity.Zero
}

internal class NestedScrollElement(
    val connection: NestedScrollConnection,
    val dispatcher: NestedScrollDispatcher? = null,
) : ModifierElement

/** Registers a parent [connection] for nested scroll dispatch. */
fun Modifier.nestedScroll(connection: NestedScrollConnection): Modifier =
    then(NestedScrollElement(connection))

/**
 * Registers a parent [connection] and binds [dispatcher] to it so the child
 * can dispatch nested-scroll phases explicitly.
 */
fun Modifier.nestedScroll(
    connection: NestedScrollConnection,
    dispatcher: NestedScrollDispatcher,
): Modifier {
    dispatcher.attach(connection)
    return then(NestedScrollElement(connection, dispatcher))
}
