package com.urkaaaz.ui

import com.urkaaaz.android.R
import com.urkaaaz.contracts.BossAttackAnimationTiming
import com.urkaaaz.contracts.BossPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BossPresentationCatalogTest {
    @Test
    fun bossesWithoutAnimationsKeepStaticArtworkForEveryPhase() {
        val keys = listOf(
            "copperwood_final_boss",
            "copperwood_siege_lord",
            "frozen_troll",
            "old_yeti_sovereign",
            "scorchbound_king",
            "thorncrown",
        )
        keys.forEach { key ->
            val presentation = BossPresentationCatalog.definition(key)
            assertEquals(null, presentation.idleAnimation)
            assertNull(presentation.campaignMarkerIdleAnimation)
            assertEquals(
                "anim_boss_${key}_idle_000",
                presentation.spriteFor(BossPhase.MARCHING),
            )
            assertEquals(
                "anim_boss_${key}_idle_000",
                presentation.spriteFor(BossPhase.ENRAGED),
            )
        }
    }

    @Test
    fun burntwoodWardenUsesItsApprovedLoopingIdleWithoutChangingItsReferenceArtBounds() {
        val presentation = BossPresentationCatalog.definition("burntwood_warden")
        val idle = requireNotNull(presentation.idleAnimation)

        assertEquals(
            "anim_boss_burntwood_warden_idle_000",
            presentation.staticSprite,
        )
        assertEquals(R.string.boss_name_burntwood_warden, presentation.nameResource)
        assertEquals(60, idle.frameCount)
        assertEquals(4_000L, idle.durationMilliseconds)
        assertEquals(512, idle.frameWidth)
        assertEquals(512, idle.frameHeight)
        assertEquals(true, idle.loops)
        assertEquals(
            BossArtBounds(
                left = 129f / 1254f,
                top = 97f / 1254f,
                right = 1144f / 1254f,
                bottom = 1152f / 1254f,
            ),
            idle.referenceArtBounds,
        )
        assertEquals(
            BossArtBounds(
                left = 93f / 512f,
                top = 134f / 512f,
                right = 426f / 512f,
                bottom = 479f / 512f,
            ),
            idle.frameArtBounds,
        )
        assertEquals(
            "anim_boss_burntwood_warden_idle_000",
            BossPresentationCatalog.idleFrameSpriteName("burntwood_warden", 0),
        )
        assertEquals(
            "anim_boss_burntwood_warden_idle_059",
            BossPresentationCatalog.idleFrameSpriteName("burntwood_warden", 59),
        )
        assertEquals(59, idle.frameIndex(3_999L))
        assertEquals(0, idle.frameIndex(4_000L))
    }

    @Test
    fun luminousMyceliumSiegeLordUsesItsApprovedIdleSequenceAndMeasuredArtworkBounds() {
        val presentation = BossPresentationCatalog.definition("luminous_mycelium_siege_lord")
        val idle = requireNotNull(presentation.idleAnimation)
        val attackLeft = requireNotNull(presentation.attackAnimation(BossAttackDirection.LEFT))
        val attackRight = requireNotNull(presentation.attackAnimation(BossAttackDirection.RIGHT))
        val death = requireNotNull(presentation.deathAnimation())
        val hitOverlay = requireNotNull(presentation.hitOverlayAnimation)

        assertEquals(
            "anim_boss_luminous_mycelium_siege_lord_idle_000",
            presentation.staticSprite,
        )
        assertEquals(
            R.string.boss_name_luminous_mycelium_siege_lord,
            presentation.nameResource,
        )
        assertEquals(75, idle.frameCount)
        assertEquals(5_042L, idle.durationMilliseconds)
        assertEquals(384, idle.frameWidth)
        assertEquals(384, idle.frameHeight)
        assertEquals(
            BossArtBounds(
                left = 283f / 1254f,
                top = 130f / 1254f,
                right = 962f / 1254f,
                bottom = 1105f / 1254f,
            ),
            idle.referenceArtBounds,
        )
        assertEquals(idle.referenceArtBounds, presentation.staticArtBounds)
        assertEquals(
            BossArtBounds(
                left = 87f / 384f,
                top = 39f / 384f,
                right = 295f / 384f,
                bottom = 339f / 384f,
            ),
            idle.frameArtBounds,
        )
        assertEquals(
            "anim_boss_luminous_mycelium_siege_lord_idle_000",
            BossPresentationCatalog.idleFrameSpriteName("luminous_mycelium_siege_lord", 0),
        )
        assertEquals(
            "anim_boss_luminous_mycelium_siege_lord_idle_074",
            BossPresentationCatalog.idleFrameSpriteName("luminous_mycelium_siege_lord", 74),
        )
        assertEquals(
            720f,
            432f * presentation.visualScale * idle.referenceArtBounds.height,
            0.01f,
        )
        assertEquals(60, attackLeft.frameCount)
        assertEquals(BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_DURATION_MILLISECONDS, attackLeft.durationMilliseconds)
        assertEquals(512, attackLeft.frameWidth)
        assertEquals(384, attackLeft.frameHeight)
        assertEquals(false, attackLeft.loops)
        assertEquals(
            BossArtBounds(
                left = 192f / 512f,
                top = 114f / 384f,
                right = 347f / 512f,
                bottom = 337f / 384f,
            ),
            attackLeft.frameArtBounds,
        )
        assertEquals(60, attackRight.frameCount)
        assertEquals(attackLeft.durationMilliseconds, attackRight.durationMilliseconds)
        assertEquals(512, attackRight.frameWidth)
        assertEquals(384, attackRight.frameHeight)
        assertEquals(false, attackRight.loops)
        assertEquals(
            BossArtBounds(
                left = 165f / 512f,
                top = 114f / 384f,
                right = 319f / 512f,
                bottom = 337f / 384f,
            ),
            attackRight.frameArtBounds,
        )
        assertEquals(
            "anim_boss_luminous_mycelium_siege_lord_attack_left_059",
            BossPresentationCatalog.attackFrameSpriteName(
                "luminous_mycelium_siege_lord",
                BossAttackDirection.LEFT,
                59,
            ),
        )
        assertEquals(
            "anim_boss_luminous_mycelium_siege_lord_attack_right_059",
            BossPresentationCatalog.attackFrameSpriteName(
                "luminous_mycelium_siege_lord",
                BossAttackDirection.RIGHT,
                59,
            ),
        )
        assertEquals(60, death.frameCount)
        assertEquals(4_000L, death.durationMilliseconds)
        assertEquals(512, death.frameWidth)
        assertEquals(384, death.frameHeight)
        assertEquals(false, death.loops)
        assertEquals(
            BossArtBounds(
                left = 178f / 512f,
                top = 114f / 384f,
                right = 333f / 512f,
                bottom = 337f / 384f,
            ),
            death.frameArtBounds,
        )
        assertEquals(
            "anim_boss_luminous_mycelium_siege_lord_death_059",
            BossPresentationCatalog.deathFrameSpriteName("luminous_mycelium_siege_lord", 59),
        )
        assertEquals("hit_overlay", hitOverlay.sequenceType)
        assertEquals(12, hitOverlay.frameCount)
        assertEquals(500L, hitOverlay.durationMilliseconds)
        assertEquals(512, hitOverlay.frameWidth)
        assertEquals(512, hitOverlay.frameHeight)
        assertEquals(1.8f, hitOverlay.canvasSizeToUnitSpriteHeight, 0f)
        assertEquals(24, hitOverlay.startAttackFrameIndex)
        assertEquals(11, hitOverlay.frameIndex(499L))
        assertEquals(
            "anim_boss_luminous_mycelium_siege_lord_hit_overlay_011",
            BossPresentationCatalog.hitOverlayFrameSpriteName(
                "luminous_mycelium_siege_lord",
                11,
            ),
        )
    }

    @Test
    fun boulderbloomUsesItsStaticSpriteAndLoopingWalkFrames() {
        val presentation = BossPresentationCatalog.definition("boulderbloom")
        val walk = requireNotNull(presentation.walkAnimation)
        val attackLeft = requireNotNull(
            presentation.attackAnimation(BossAttackDirection.LEFT),
        )

        assertEquals("anim_boss_boulderbloom_idle_000", presentation.staticSprite)
        assertEquals(1.29f, presentation.visualScale, 0f)
        assertEquals(32, walk.frameCount)
        assertEquals(4_000L, walk.durationMilliseconds)
        assertEquals(480, walk.frameWidth)
        assertEquals(576, walk.frameHeight)
        assertEquals(true, walk.loops)
        assertEquals(
            "anim_boss_boulderbloom_walk_000",
            BossPresentationCatalog.walkFrameSpriteName("boulderbloom", 0),
        )
        assertEquals(
            "anim_boss_boulderbloom_walk_031",
            BossPresentationCatalog.walkFrameSpriteName("boulderbloom", 31),
        )
        assertEquals(45, attackLeft.frameCount)
        assertEquals(3_000L, attackLeft.durationMilliseconds)
        assertEquals(576, attackLeft.frameWidth)
        assertEquals(768, attackLeft.frameHeight)
        assertEquals(false, attackLeft.loops)
        assertEquals(walk.referenceArtBounds, attackLeft.referenceArtBounds)
        assertEquals(1145f / 1374f, attackLeft.referenceCanvasAspect, 0f)
        assertEquals(
            BossArtBounds(
                left = 162f / 576f,
                top = 356f / 768f,
                right = 437f / 576f,
                bottom = 659f / 768f,
            ),
            attackLeft.frameArtBounds,
        )
        assertEquals(
            "anim_boss_boulderbloom_attack_left_000",
            BossPresentationCatalog.attackFrameSpriteName(
                "boulderbloom",
                BossAttackDirection.LEFT,
                0,
            ),
        )
        assertEquals(
            "anim_boss_boulderbloom_attack_left_044",
            BossPresentationCatalog.attackFrameSpriteName(
                "boulderbloom",
                BossAttackDirection.LEFT,
                44,
            ),
        )
        assertNull(presentation.attackAnimation(BossAttackDirection.RIGHT))
    }

    @Test
    fun campaignMarkerIdlesDoNotChangeBattlefieldAnimationStates() {
        val boulderbloom = BossPresentationCatalog.definition("boulderbloom")
        val boulderbloomIdle = requireNotNull(boulderbloom.campaignMarkerIdleAnimation)
        val oak = BossPresentationCatalog.definition("ancient_war_oak")
        val oakCampaignIdle = requireNotNull(oak.campaignMarkerIdleAnimation)

        assertNull(boulderbloom.idleAnimation)
        assertEquals("campaign_idle", boulderbloomIdle.sequenceType)
        assertEquals(32, boulderbloomIdle.frameCount)
        assertEquals(4_000L, boulderbloomIdle.durationMilliseconds)
        assertEquals(480, boulderbloomIdle.frameWidth)
        assertEquals(480, boulderbloomIdle.frameHeight)
        assertEquals(0, boulderbloomIdle.frameIndex(0L))
        assertEquals(31, boulderbloomIdle.frameIndex(3_999L))
        assertEquals(0, boulderbloomIdle.frameIndex(4_000L))
        assertEquals(
            "anim_boss_boulderbloom_campaign_idle_000",
            BossPresentationCatalog.campaignMarkerIdleFrameSpriteName("boulderbloom", 0),
        )
        assertEquals(
            "anim_boss_boulderbloom_campaign_idle_031",
            BossPresentationCatalog.campaignMarkerIdleFrameSpriteName("boulderbloom", 31),
        )

        assertEquals("idle", oakCampaignIdle.sequenceType)
        assertEquals(oak.idleAnimation?.frameCount, oakCampaignIdle.frameCount)
        assertEquals(
            "anim_boss_ancient_war_oak_idle_000",
            BossPresentationCatalog.campaignMarkerIdleFrameSpriteName("ancient_war_oak", 0),
        )
    }

    @Test
    fun ancientWarOakUsesTheApprovedIdleAndKeepsAStaticFallback() {
        val presentation = BossPresentationCatalog.definition("ancient_war_oak")
        val animation = requireNotNull(presentation.idleAnimation)

        assertEquals("boss_ancient_war_oak_idle_fallback", presentation.staticSprite)
        assertEquals(5f / 3f, presentation.visualScale, 0f)
        assertEquals(75, animation.frameCount)
        assertEquals(5_042L, animation.durationMilliseconds)
        assertEquals(384, animation.frameWidth)
        assertEquals(384, animation.frameHeight)
        assertEquals(
            "anim_boss_ancient_war_oak_idle_000",
            BossPresentationCatalog.idleFrameSpriteName("ancient_war_oak", 0),
        )
        assertEquals(
            "anim_boss_ancient_war_oak_idle_074",
            BossPresentationCatalog.idleFrameSpriteName("ancient_war_oak", 74),
        )
    }

    @Test
    fun ancientWarOakHasBothApprovedDirectionalAttackSequences() {
        val presentation = BossPresentationCatalog.definition("ancient_war_oak")
        val attack = requireNotNull(presentation.attackAnimation(BossAttackDirection.RIGHT))
        val leftAttack = requireNotNull(presentation.attackAnimation(BossAttackDirection.LEFT))

        assertEquals(false, attack.loops)
        assertEquals(false, leftAttack.loops)
        assertEquals(
            BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_FRAME_COUNT,
            attack.frameCount,
        )
        assertEquals(attack.frameCount, leftAttack.frameCount)
        assertEquals(
            BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_DURATION_MILLISECONDS,
            attack.durationMilliseconds,
        )
        assertEquals(attack.durationMilliseconds, leftAttack.durationMilliseconds)
        assertEquals(512, attack.frameWidth)
        assertEquals(384, attack.frameHeight)
        assertEquals(512, leftAttack.frameWidth)
        assertEquals(384, leftAttack.frameHeight)
        assertEquals(
            BossArtBounds(
                left = 168f / 512f,
                top = 93f / 384f,
                right = 347f / 512f,
                bottom = 285f / 384f,
            ),
            leftAttack.frameArtBounds,
        )
        assertEquals(
            BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_IMPACT_FRAME_INDEX,
            attack.frameIndex(BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_WINDUP_MILLISECONDS),
        )
        assertEquals(attack.frameCount - 1, attack.frameIndex(attack.durationMilliseconds + 500L))
        assertEquals(true, attack.isFinished(attack.durationMilliseconds))
        assertEquals(
            "anim_boss_ancient_war_oak_attack_right_000",
            BossPresentationCatalog.attackFrameSpriteName(
                "ancient_war_oak",
                BossAttackDirection.RIGHT,
                0,
            ),
        )
        assertEquals(
            "anim_boss_ancient_war_oak_attack_right_059",
            BossPresentationCatalog.attackFrameSpriteName(
                "ancient_war_oak",
                BossAttackDirection.RIGHT,
                59,
            ),
        )
        assertEquals(
            "anim_boss_ancient_war_oak_attack_left_000",
            BossPresentationCatalog.attackFrameSpriteName(
                "ancient_war_oak",
                BossAttackDirection.LEFT,
                0,
            ),
        )
        assertEquals(
            "anim_boss_ancient_war_oak_attack_left_059",
            BossPresentationCatalog.attackFrameSpriteName(
                "ancient_war_oak",
                BossAttackDirection.LEFT,
                59,
            ),
        )
    }

    @Test
    fun ancientWarOakDeathAnimationIsNonLoopingAndKeepsTheCompactCanvas() {
        val death = requireNotNull(
            BossPresentationCatalog.definition("ancient_war_oak").deathAnimation(),
        )

        assertEquals(60, death.frameCount)
        assertEquals(4_000L, death.durationMilliseconds)
        assertEquals(false, death.loops)
        assertEquals(512, death.frameWidth)
        assertEquals(384, death.frameHeight)
        assertEquals(
            BossArtBounds(
                left = 168f / 512f,
                top = 93f / 384f,
                right = 347f / 512f,
                bottom = 285f / 384f,
            ),
            death.frameArtBounds,
        )
        assertEquals(
            "anim_boss_ancient_war_oak_death_000",
            BossPresentationCatalog.deathFrameSpriteName("ancient_war_oak", 0),
        )
        assertEquals(
            "anim_boss_ancient_war_oak_death_059",
            BossPresentationCatalog.deathFrameSpriteName("ancient_war_oak", 59),
        )
    }

    @Test
    fun idleFrameNameRejectsIndicesOutsideTheRegisteredSequence() {
        assertThrows(IllegalArgumentException::class.java) {
            BossPresentationCatalog.idleFrameSpriteName("ancient_war_oak", 75)
        }
    }

    @Test
    fun campaignMarkerIdleFrameNameRejectsIndicesOutsideTheRegisteredSequence() {
        assertThrows(IllegalArgumentException::class.java) {
            BossPresentationCatalog.campaignMarkerIdleFrameSpriteName("boulderbloom", 32)
        }
    }

    @Test
    fun unknownPresentationKeyIsAnExplicitError() {
        assertThrows(IllegalStateException::class.java) {
            BossPresentationCatalog.definition("missing_boss")
        }
    }
}
