package com.urkaaaz.ui

import com.urkaaaz.contracts.MatchId
import com.urkaaaz.contracts.MatchSnapshot
import com.urkaaaz.contracts.BossArchetype
import com.urkaaaz.contracts.BossAttackAnimationTiming
import com.urkaaaz.contracts.BossPhase
import com.urkaaaz.contracts.BossSnapshot
import com.urkaaaz.contracts.EntityId
import com.urkaaaz.contracts.EventId
import com.urkaaaz.contracts.MatchEvent
import com.urkaaaz.contracts.Team
import com.urkaaaz.contracts.UnitSnapshot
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

    @Test
    fun startsOnTheStaffTiltFrameBeforeTheBossDamageEvent() {
        val clock = BossHitOverlayPresentationClock()
        val state = attackState()
        val overlay = requireNotNull(
            BossPresentationCatalog.definition("luminous_mycelium_siege_lord")
                .hitOverlayAnimation,
        )
        val attack = requireNotNull(
            BossPresentationCatalog.definition("luminous_mycelium_siege_lord")
                .attackAnimation(BossAttackDirection.LEFT),
        )
        val startAt = attack.durationMilliseconds *
            overlay.startAttackFrameIndex /
            attack.frameCount
        val impactAt =
            BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_WINDUP_MILLISECONDS

        assertTrue(clock.update(state, 0L).effects.isEmpty())
        assertTrue(clock.update(state, startAt - 1L).effects.isEmpty())
        assertEquals(0, clock.update(state, startAt).effects.single().frameIndex)
        assertEquals(11, clock.update(state, impactAt - 1L).effects.single().frameIndex)

        val hit = state.copy(bossHitEffects = listOf(hitEffect("impact-event")))
        assertTrue(clock.update(hit, impactAt).effects.isEmpty())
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

    private fun attackState(): RenderState {
        val matchId = MatchId("boss-hit-overlay-tilt-match")
        val bossId = EntityId("luminous-siege-lord")
        val targetId = EntityId("target-1")
        val snapshot = MatchSnapshot(
            matchId = matchId,
            units = listOf(
                UnitSnapshot(
                    entityId = targetId,
                    team = Team.BLUE,
                    unitType = "DEFENDER",
                    x = 1_200f,
                    y = 420f,
                    health = 100,
                ),
            ),
            boss = BossSnapshot(
                entityId = bossId,
                profileId = "boss.central-luminous-mycelium.level-45",
                presentationKey = "luminous_mycelium_siege_lord",
                archetype = BossArchetype.CENTRAL_OBJECTIVE,
                phase = BossPhase.IDLE,
                x = 3_600f,
                groundY = 3_200f,
                collisionWidth = 432f,
                collisionHeight = 576f,
                health = 8_000,
                maxHealth = 12_000,
            ),
        )
        return RenderStateMapper.map(
            snapshot,
            listOf(
                MatchEvent.BossUnitAttackStarted(
                    eventId = EventId("attack-tilt"),
                    matchId = matchId,
                    simulationTimeMilliseconds = 0L,
                    bossId = bossId,
                    targetTeam = Team.BLUE,
                    targetIds = listOf(targetId),
                    impactDelayMilliseconds =
                        BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_WINDUP_MILLISECONDS,
                ),
            ),
        )
    }

    private fun hitEffect(eventId: String) = BossHitEffectRenderState(
        eventId = eventId,
        targetId = "target-1",
        presentationKey = "luminous_mycelium_siege_lord",
        x = 1_200f,
        y = 420f,
    )
}
