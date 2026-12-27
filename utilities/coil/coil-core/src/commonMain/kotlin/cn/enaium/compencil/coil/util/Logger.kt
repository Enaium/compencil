/*
 * Copyright © 2026 Coil Contributors
 * Copyright © 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.compencil.coil.util

import kotlin.jvm.JvmOverloads

/** Receives image loader diagnostics. */
interface Logger {

    /** The minimum level this logger accepts. */
    var minLevel: Level

    fun log(
        tag: String,
        level: Level,
        message: String?,
        throwable: Throwable? = null,
    )

    enum class Level {
        Verbose,
        Debug,
        Info,
        Warn,
        Error;

        companion object {
            @Deprecated("Use Verbose.")
            val VERBOSE: Level get() = Verbose

            @Deprecated("Use Debug.")
            val DEBUG: Level get() = Debug

            @Deprecated("Use Info.")
            val INFO: Level get() = Info

            @Deprecated("Use Warn.")
            val WARN: Level get() = Warn

            @Deprecated("Use Error.")
            val ERROR: Level get() = Error
        }
    }
}

/** A logger that drops every message. */
object EmptyLogger : Logger {
    override var minLevel: Logger.Level = Logger.Level.Error

    override fun log(
        tag: String,
        level: Logger.Level,
        message: String?,
        throwable: Throwable?,
    ) = Unit
}

/** A [Logger] that writes to the platform's standard output. */
class DebugLogger @JvmOverloads constructor(
    override var minLevel: Logger.Level = Logger.Level.Debug,
) : Logger {

    override fun log(tag: String, level: Logger.Level, message: String?, throwable: Throwable?) {
        if (message != null) {
            println("${level.name}/$tag: $message")
        }
        if (throwable != null) {
            println("${level.name}/$tag: ${throwable.stackTraceToString()}")
        }
    }
}
