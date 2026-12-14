/*
 * Copyright © 2017-Present the original author or authors.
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

//package org.koin.core.time
//
//import org.koin.mp.KoinPlatformTimeTools
//import kotlin.time.Duration
//import kotlin.time.Duration.Companion.ZERO
//import kotlin.time.DurationUnit
//import kotlin.time.toDuration
//
//class Timer {
//
//    val start: Duration = KoinPlatformTimeTools.getTimeInNanoSeconds().toDuration(DurationUnit.NANOSECONDS)
//    var end: Duration = ZERO
//        private set
//    private var time: Duration = ZERO
//
//    fun stop() {
//        if (end == ZERO) {
//            end = KoinPlatformTimeTools.getTimeInNanoSeconds().toDuration(DurationUnit.NANOSECONDS)
//            time = end - start
//        }
//    }
//
//    fun getTimeInSeconds() = time.toDouble(DurationUnit.SECONDS)
//    fun getTimeInMillis() = time.toDouble(DurationUnit.MILLISECONDS)
//    fun getTimeInNanos() = time.toDouble(DurationUnit.NANOSECONDS)
//
//    companion object {
//        const val NANO_TO_MILLI = 1_000_000.0
//        fun start(): Timer = Timer()
//    }
//}
