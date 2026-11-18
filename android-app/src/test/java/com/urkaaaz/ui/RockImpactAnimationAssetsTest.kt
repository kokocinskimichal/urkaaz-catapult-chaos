package com.urkaaaz.ui

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RockImpactAnimationAssetsTest {
    @Test
    fun impactFramesAreACompleteTransparentSequenceInsideTheCanvas() {
        val drawableDirectory = File("src/main/res/drawable-nodpi")
        assertTrue("Drawable directory is missing", drawableDirectory.isDirectory)
        val files = requireNotNull(drawableDirectory.listFiles()) {
            "Could not list ${drawableDirectory.path}"
        }.filter {
            it.name.startsWith("anim_ammunition_rock_impact_") && it.extension == "png"
        }.sortedBy(File::getName)

        assertEquals(32, files.size)
        files.forEachIndexed { index, file ->
            assertEquals(
                "anim_ammunition_rock_impact_%03d.png".format(index),
                file.name,
            )
            val image = requireNotNull(ImageIO.read(file)) {
                "Impact frame $index is not a PNG"
            }
            assertEquals(512, image.width)
            assertEquals(474, image.height)
            assertTrue("Impact frame $index has no alpha channel", image.colorModel.hasAlpha())
            assertFalse("Impact frame $index touches the canvas edge", hasVisibleEdgePixel(image))
        }
    }

    private fun hasVisibleEdgePixel(image: BufferedImage): Boolean =
        (0 until image.width).any { x ->
            image.getRGB(x, 0).ushr(24) > 0 ||
                image.getRGB(x, image.height - 1).ushr(24) > 0
        } || (0 until image.height).any { y ->
            image.getRGB(0, y).ushr(24) > 0 ||
                image.getRGB(image.width - 1, y).ushr(24) > 0
        }
}
