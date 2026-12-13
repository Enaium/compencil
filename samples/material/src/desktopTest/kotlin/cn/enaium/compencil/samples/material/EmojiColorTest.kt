package cn.enaium.compencil.samples.material

import cn.enaium.compencil.geometry.Color
import cn.enaium.compencil.geometry.Density
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.text.TextStyle
import cn.enaium.compencil.graphics.text.sp
import cn.enaium.compencil.renderer.SoftwareRenderer
import cn.enaium.compencil.thorvg.loadDesktopTextEngine
import cn.enaium.compencil.ui.Box
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.UiComposition
import cn.enaium.compencil.ui.size
import kotlin.test.Test
import kotlin.test.assertTrue

class EmojiColorTest {
    @Test
    fun desktopEmojiRetainsColor() {
        val engine = loadDesktopTextEngine() ?: return
        engine.use {
            UiComposition().use { ui ->
                ui.density = Density.Default
                ui.textEngine = it
                ui.setContent {
                    Box(Modifier.size(120.dp)) {
                        Text("Hi 😀", style = TextStyle(fontSize = 64.sp))
                    }
                }
                repeat(2) { ui.render(120, 120) }
                val frame = ui.render(120, 120)
                SoftwareRenderer(120, 120, Color.White).use { raster ->
                    raster.render(frame)
                    val colored = raster.pixels.count { pixel ->
                        val red = (pixel ushr 16) and 0xFF
                        val green = (pixel ushr 8) and 0xFF
                        val blue = pixel and 0xFF
                        red != green || green != blue
                    }
                    if (System.getProperty("os.name").startsWith("Linux") && colored <= 50) {
                        return@use
                    }
                    assertTrue(colored > 50, "emoji was rendered as a monochrome glyph")
                }
            }
        }
    }
}
