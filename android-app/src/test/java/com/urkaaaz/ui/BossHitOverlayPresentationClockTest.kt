package com.urkaaaz.ui

import com.urkaaaz.contracts.MatchId
import com.urkaaaz.contracts.MatchSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BossHitOverlayPresentationClockTest {
    @Test
    fun playsEachHitOnceAndExpiresAfterTheAnimationDuration() {
        val clock = BossHitOverlayPresentationClock()
        val effect = hitEffect("hit-1")

        assertEquals(0, clock.update(state(effect), 0L).effects.single().frameIndex)
        assertEquals(2, clock.update(state(effect), 100L).effects.single().frameIndex)
        assertEquals(11, clock.update(state(effect), 499L).effects.single().frameIndex)
        assertTrue(clock.update(state(effect), 500L).effects.isEmpty())
    }

    @Test
    fun pausesAndResumesWithoutAdvancingTheEffect() {
        val clock = BossHitOverlayPresentationClock()
        val effect = hitEffect("hit-1")

        clock.update(state(effect), 0L)
        assertEquals(2, clock.update(state(effect), 100L).effects.single().frameIndex)
        assertEquals(
            2,
            clock.update(state(effect, isPaused = true), 200L).effects.single().frameIndex,
        )
        assertEquals(2, clock.update(state(effect), 1_000L).effects.single().frameIndex)
        assertEquals(4, clock.update(state(effect), 1_100L).effects.single().frameIndex)
    }

    private fun state(
        effect: BossHitEffectRenderState,
        isPaused: Boolean = false,
    ): RenderState =
        RenderStateMapper.map(
            MatchSnapshot(matchId = MatchId("boss-hit-overlay-match")),
        ).copy(
            isPaused = isPaused,
            bossHitEffects = listOf(effect),
        )

    private fun hitEffect(eventId: String) = BossHitEffectRenderState(
        eventId = eventId,
        targetId = "target-1",
        presentationKey = "luminous_mycelium_siege_lord",
        x = 1_200f,
        y = 420f,
    )
}
