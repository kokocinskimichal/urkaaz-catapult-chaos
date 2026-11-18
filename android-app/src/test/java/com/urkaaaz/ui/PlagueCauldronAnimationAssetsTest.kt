package com.urkaaaz.ui

import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlagueCauldronAnimationAssetsTest {
    @Test
    fun impactFramesAreACompleteTransparentSequenceReusedForTheCloud() {
        val drawableDirectory = File("src/main/res/drawable-nodpi")
        assertTrue("Drawable directory is missing", drawableDirectory.isDirectory)
        val files = requireNotNull(drawableDirectory.listFiles()) {
            "Could not list ${drawableDirectory.path}"
        }.filter {
            it.name.startsWith("anim_ammunition_plague_cauldron_impact_") && it.extension == "png"
        }.sortedBy(File::getName)

        assertEquals(24, files.size)
        files.forEachIndexed { index, file ->
            assertEquals(
                "anim_ammunition_plague_cauldron_impact_%03d.png".format(index),
                file.name,
            )
            val image = requireNotNull(ImageIO.read(file)) {
                "Impact frame $index is not a PNG"
            }
            assertEquals(768, image.width)
            assertEquals(576, image.height)
            assertTrue("Impact frame $index has no alpha channel", image.colorModel.hasAlpha())
            assertFalse("Impact frame $index touches the canvas edge", hasVisibleEdgePixel(image))
        }

        val finalCloud = requireNotNull(ImageIO.read(files.last()))
        val bounds = requireNotNull(visibleAlphaBounds(finalCloud)) { "Final cloud frame is empty" }
        assertTrue("Final cloud is too close to a horizontal edge", bounds.x >= 92)
        assertTrue(
            "Final cloud is too close to the right edge",
            finalCloud.width - bounds.x - bounds.width >= 92,
        )
        assertTrue("Final cloud is too close to the top edge", bounds.y >= 46)
        assertTrue(
            "Final cloud is too close to the bottom edge",
            finalCloud.height - bounds.y - bounds.height >= 46,
        )
    }

    private fun hasVisibleEdgePixel(image: BufferedImage): Boolean =
        (0 until image.width).any { x ->
            image.getRGB(x, 0).ushr(24) > 0 ||
                image.getRGB(x, image.height - 1).ushr(24) > 0
        } || (0 until image.height).any { y ->
            image.getRGB(0, y).ushr(24) > 0 ||
                image.getRGB(image.width - 1, y).ushr(24) > 0
        }

    private fun visibleAlphaBounds(image: BufferedImage): Rectangle? {
        var left = image.width
        var top = image.height
        var right = -1
        var bottom = -1
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                if (image.getRGB(x, y).ushr(24) > 0) {
                    left = minOf(left, x)
                    top = minOf(top, y)
                    right = maxOf(right, x)
                    bottom = maxOf(bottom, y)
                }
            }
        }
        return if (right < left || bottom < top) {
            null
        } else {
            Rectangle(left, top, right - left + 1, bottom - top + 1)
        }
    }
}
