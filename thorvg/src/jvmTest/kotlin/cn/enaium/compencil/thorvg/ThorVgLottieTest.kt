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

package cn.enaium.compencil.thorvg

import cn.enaium.compencil.graphics.ImageDecoders
import cn.enaium.compencil.graphics.ImageSource
import cn.enaium.compencil.graphics.animationInfo
import cn.enaium.compencil.graphics.decodeFrame
import cn.enaium.compencil.graphics.decode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ThorVgLottieTest {

    private val pulseLottie = """
        {"v":"5.7.4","fr":30,"ip":0,"op":30,"w":32,"h":32,"nm":"slide","ddd":0,"assets":[],"layers":[
          {"ddd":0,"ind":1,"ty":4,"nm":"shape","sr":1,"ks":{
            "o":{"a":0,"k":100},"r":{"a":0,"k":0},
            "p":{"a":1,"k":[
              {"t":0,"s":[8,16,0],"e":[24,16,0],"i":{"x":0.5,"y":0.5},"o":{"x":0.5,"y":0.5}},
              {"t":30,"s":[24,16,0]}
            ]},
            "a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]}},
            "ao":0,"shapes":[{"ty":"gr","it":[
              {"ty":"rc","d":1,"s":{"a":0,"k":[8,8]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0}},
              {"ty":"fl","c":{"a":0,"k":[1,0,0,1]},"o":{"a":0,"k":100},"r":1},
              {"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
            ]}],"ip":0,"op":30,"st":0,"bm":0}
        ]}
    """.trimIndent().encodeToByteArray()

    @Test
    fun lottieExposesIntrinsicSizeAndAnimationMetadata() {
        val source = ImageSource.lottie(pulseLottie)
        assertEquals(32 to 32, source.intrinsicSize()?.let { it.width to it.height })
        val info = assertNotNull(ThorVgImageDecoder.animationInfo(source))
        assertTrue(info.frameCount > 1, "unexpected Lottie frame count ${info.frameCount}")
        assertTrue(info.durationMillis > 0L, "unexpected Lottie duration ${info.durationMillis}")
    }

    @Test
    fun lottieFramesRenderDistinctImagesThroughTheDecoder() {
        val source = ImageSource.lottie(pulseLottie)
        val first = ThorVgImageDecoder.decodeFrame(source, 0)
        val info = assertNotNull(ThorVgImageDecoder.animationInfo(source))
        val last = ThorVgImageDecoder.decodeFrame(source, info.frameCount - 1)
        val staticDecoded = ThorVgImageDecoder.decode(source)
        assertEquals(32, first.width)
        assertEquals(32, first.height)
        val firstRed = first.pixels.count { (it and 0x00FF0000) != 0 }
        val lastRed = last.pixels.count { (it and 0x00FF0000) != 0 }
        val staticRed = staticDecoded.pixels.count { (it and 0x00FF0000) != 0 }
        assertTrue(firstRed > 0, "first Lottie frame was empty")
        assertTrue(
            !first.pixels.contentEquals(last.pixels),
            "Lottie frames did not animate: $firstRed/$lastRed/$staticRed",
        )
        assertTrue(first.pixels.contentEquals(staticDecoded.pixels), "static decode did not use frame 0")
        ImageDecoders.register(ThorVgImageDecoder)
        try {
            assertEquals(info, ImageSource.lottie(pulseLottie).animationInfo())
        } finally {
            ImageDecoders.unregister(ThorVgImageDecoder)
        }
    }
}
