package com.urkaaaz.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BossPresentationLayoutTest {
    @Test
    fun frameArtWithTransparentReferencePaddingStaysOnTheGroundAnchor() {
        val animation = BossSpriteAnimationDefinition(
            frameCount = 1,
            durationMilliseconds = 1L,
            frameWidth = 384,
            frameHeight = 384,
            referenceArtBounds = BossArtBounds(
                left = 0.2f,
                top = 0.1f,
                right = 0.8f,
                bottom = 0.9f,
            ),
            frameArtBounds = BossArtBounds(
                left = 0.2f,
                top = 0.1f,
                right = 0.8f,
                bottom = 0.9f,
            ),
        )
        val groundBaselineY = 500f
        val bounds = BossPresentationLayout.frameDrawBoundsAtGroundBaseline(
            centerX = 200f,
            groundBaselineY = groundBaselineY,
            visualWidth = 300f,
            visualHeight = 300f,
            animation = animation,
        )
        val visibleBottom = bounds.baselineY -
            (1f - animation.frameArtBounds.bottom) * bounds.height

        assertEquals(groundBaselineY, visibleBottom, 0.001f)
    }

    @Test
    fun staticArtworkBoundsKeepArtworkCenteredAndOnItsGroundBaseline() {
        val centerX = 200f
        val baselineY = 500f
        val visualWidth = 240f
        val visualHeight = 360f
        val artBounds = BossArtBounds(
            left = 0.2f,
            top = 0.1f,
            right = 0.8f,
            bottom = 0.9f,
        )
        val drawBounds = BossPresentationLayout.staticDrawBounds(
            centerX = centerX,
            baselineY = baselineY,
            visualWidth = visualWidth,
            visualHeight = visualHeight,
            artBounds = artBounds,
        )
        val artCenterX = drawBounds.centerX +
            (artBounds.centerX - 0.5f) * drawBounds.width
        val artBottom = drawBounds.baselineY -
            (1f - artBounds.bottom) * drawBounds.height

        assertEquals(visualWidth, drawBounds.width * artBounds.width, 0.001f)
        assertEquals(visualHeight, drawBounds.height * artBounds.height, 0.001f)
        assertEquals(centerX, artCenterX, 0.001f)
        assertEquals(baselineY, artBottom, 0.001f)
    }

    @Test
    fun warOakHitboxIsInsetWhileTheVisibleTreeKeepsItsPreviousSize() {
        val presentation = BossPresentationCatalog.definition("ancient_war_oak")
        val animation = requireNotNull(presentation.idleAnimation)
        val collisionWidth = 432f
        val collisionHeight = 576f
        val fittedVisualWidth = collisionWidth * presentation.visualScale
        val fittedVisualHeight = fittedVisualWidth
        val visibleWidth = fittedVisualWidth * animation.referenceArtBounds.width
        val visibleHeight = fittedVisualHeight * animation.referenceArtBounds.height

        assertTrue(collisionWidth < visibleWidth)
        assertTrue(collisionHeight < visibleHeight)
        assertEquals(
            720f * animation.referenceArtBounds.width,
            visibleWidth,
            0.001f,
        )
        assertEquals(
            720f * animation.referenceArtBounds.height,
            visibleHeight,
            0.001f,
        )
    }

    @Test
    fun warOakVisibleArtFollowsItsAdjustedHitboxAndKeepsItsRootsOnTheBaseline() {
        val presentation = BossPresentationCatalog.definition("ancient_war_oak")
        val animation = requireNotNull(presentation.idleAnimation)
        val originalWidth = 400f
        val originalHeight = 500f
        val baselineY = 500f
        val bounds = BossPresentationLayout.frameDrawBounds(
            centerX = 200f,
            baselineY = baselineY,
            visualWidth = originalWidth * presentation.visualScale,
            visualHeight = originalHeight * presentation.visualScale,
            animation = animation,
        )
        val visibleWidth = bounds.width * animation.frameArtBounds.width
        val visibleHeight = bounds.height * animation.frameArtBounds.height
        val visibleBottom = bounds.baselineY -
            (1f - animation.frameArtBounds.bottom) * bounds.height

        assertEquals(
            originalWidth * presentation.visualScale *
                animation.referenceArtBounds.width,
            visibleWidth,
            0.001f,
        )
        assertEquals(
            originalHeight * presentation.visualScale *
                animation.referenceArtBounds.height,
            visibleHeight,
            0.001f,
        )
        assertEquals(baselineY, visibleBottom, 0.001f)
    }

    @Test
    fun expandedAnimationCanvasMapsBackToTheOriginalArtSizeAndGroundAnchor() {
        val animation = requireNotNull(
            BossPresentationCatalog.definition("ancient_war_oak").idleAnimation,
        )
        val centerX = 200f
        val baselineY = 500f
        val visualWidth = 400f
        val visualHeight = 500f
        val drawBounds = BossPresentationLayout.frameDrawBounds(
            centerX = centerX,
            baselineY = baselineY,
            visualWidth = visualWidth,
            visualHeight = visualHeight,
            animation = animation,
        )
        val frameBounds = animation.frameArtBounds
        val referenceBounds = animation.referenceArtBounds
        val artLeft = drawBounds.centerX - drawBounds.width / 2f +
            frameBounds.left * drawBounds.width
        val artRight = drawBounds.centerX - drawBounds.width / 2f +
            frameBounds.right * drawBounds.width
        val artTop = drawBounds.baselineY - drawBounds.height +
            frameBounds.top * drawBounds.height
        val artBottom = drawBounds.baselineY - drawBounds.height +
            frameBounds.bottom * drawBounds.height

        assertEquals(
            centerX - visualWidth / 2f + referenceBounds.left * visualWidth,
            artLeft,
            0.001f,
        )
        assertEquals(
            centerX - visualWidth / 2f + referenceBounds.right * visualWidth,
            artRight,
            0.001f,
        )
        assertEquals(
            baselineY - visualHeight + referenceBounds.top * visualHeight,
            artTop,
            0.001f,
        )
        assertEquals(
            baselineY - visualHeight + referenceBounds.bottom * visualHeight,
            artBottom,
            0.001f,
        )
    }

    @Test
    fun leftAttackCanvasKeepsTheVisibleOakSizeAndRootBaseline() {
        val presentation = BossPresentationCatalog.definition("ancient_war_oak")
        val animation = requireNotNull(presentation.attackAnimation(BossAttackDirection.LEFT))
        val visualWidth = 400f
        val visualHeight = 500f
        val baselineY = 500f
        val bounds = BossPresentationLayout.frameDrawBounds(
            centerX = 200f,
            baselineY = baselineY,
            visualWidth = visualWidth,
            visualHeight = visualHeight,
            animation = animation,
        )
        val visibleWidth = bounds.width * animation.frameArtBounds.width
        val visibleHeight = bounds.height * animation.frameArtBounds.height
        val visibleBottom = bounds.baselineY -
            (1f - animation.frameArtBounds.bottom) * bounds.height

        assertEquals(
            visualWidth * animation.referenceArtBounds.width,
            visibleWidth,
            0.001f,
        )
        assertEquals(
            visualHeight * animation.referenceArtBounds.height,
            visibleHeight,
            0.001f,
        )
        assertEquals(baselineY, visibleBottom, 0.001f)
    }

    @Test
    fun boulderbloomWalkFramesKeepReferenceArtSizeAndGroundBaseline() {
        val presentation = BossPresentationCatalog.definition("boulderbloom")
        val animation = requireNotNull(presentation.walkAnimation)
        val visualWidth = 431f * presentation.visualScale
        val visualHeight = 517.2f * presentation.visualScale
        val baselineY = 500f
        val bounds = BossPresentationLayout.frameDrawBounds(
            centerX = 200f,
            baselineY = baselineY,
            visualWidth = visualWidth,
            visualHeight = visualHeight,
            animation = animation,
        )
        val visibleHeight = bounds.height * animation.frameArtBounds.height
        val visibleBottom = bounds.baselineY -
            (1f - animation.frameArtBounds.bottom) * bounds.height
        val referenceVisibleBottom =
            baselineY - (1f - animation.referenceArtBounds.bottom) * visualHeight

        assertEquals(
            visualHeight * animation.referenceArtBounds.height,
            visibleHeight,
            0.001f,
        )
        assertEquals(referenceVisibleBottom, visibleBottom, 0.001f)
    }
}
