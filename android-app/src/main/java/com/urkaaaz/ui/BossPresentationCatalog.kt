package com.urkaaaz.ui

import com.urkaaaz.android.R
import com.urkaaaz.contracts.BossAttackAnimationTiming
import com.urkaaaz.contracts.BossPhase

data class BossArtBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    init {
        require(left >= 0f && top >= 0f && right <= 1f && bottom <= 1f)
        require(right > left && bottom > top)
    }

    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
}

enum class BossAttackDirection { LEFT, RIGHT }

/**
 * One generated boss frame sequence. [referenceArtBounds] describes where the
 * static reference art sits on its own canvas, [frameArtBounds] where the same
 * body sits on frame 0 of this sequence, so every sequence of a boss can be laid
 * out at the same world size regardless of its generated canvas.
 */
data class BossSpriteAnimationDefinition(
    val frameCount: Int,
    val durationMilliseconds: Long,
    val frameWidth: Int,
    val frameHeight: Int,
    val referenceArtBounds: BossArtBounds,
    val frameArtBounds: BossArtBounds,
    val loops: Boolean = true,
    val referenceCanvasAspect: Float = 1f,
) {
    init {
        require(frameCount > 0)
        require(durationMilliseconds > 0L)
        require(frameWidth > 0 && frameHeight > 0)
        require(referenceCanvasAspect > 0f)
    }

    fun frameIndex(elapsedMilliseconds: Long): Int {
        val clamped = elapsedMilliseconds.coerceAtLeast(0L)
        val position = if (loops) {
            clamped % durationMilliseconds
        } else {
            clamped.coerceAtMost(durationMilliseconds - 1L)
        }
        return (position * frameCount / durationMilliseconds).toInt()
    }

    fun isFinished(elapsedMilliseconds: Long): Boolean =
        !loops && elapsedMilliseconds >= durationMilliseconds
}

typealias BossIdleAnimationDefinition = BossSpriteAnimationDefinition

data class BossHitOverlayAnimationDefinition(
    val sequenceType: String,
    val frameCount: Int,
    val durationMilliseconds: Long,
    val frameWidth: Int,
    val frameHeight: Int,
    val canvasSizeToUnitSpriteHeight: Float,
    val startAttackFrameIndex: Int,
) {
    init {
        require(sequenceType.matches(Regex("[a-z][a-z0-9_]*")))
        require(frameCount > 0)
        require(durationMilliseconds > 0L)
        require(frameWidth > 0 && frameHeight > 0)
        require(canvasSizeToUnitSpriteHeight > 0f)
        require(startAttackFrameIndex >= 0)
    }

    fun frameIndex(elapsedMilliseconds: Long): Int {
        val position = elapsedMilliseconds.coerceAtLeast(0L)
            .coerceAtMost(durationMilliseconds - 1L)
        return (position * frameCount / durationMilliseconds).toInt()
    }
}

data class CampaignMarkerIdleAnimationDefinition(
    val sequenceType: String,
    val frameCount: Int,
    val durationMilliseconds: Long,
    val frameWidth: Int,
    val frameHeight: Int,
) {
    init {
        require(sequenceType.matches(Regex("[a-z][a-z0-9_]*"))) {
            "campaign marker animation sequence type is invalid"
        }
        require(frameCount > 0) { "campaign marker animation must contain frames" }
        require(durationMilliseconds > 0L) {
            "campaign marker animation duration must be positive"
        }
        require(frameWidth > 0 && frameHeight > 0) {
            "campaign marker animation dimensions must be positive"
        }
    }

    fun frameIndex(elapsedMilliseconds: Long): Int {
        val position = elapsedMilliseconds.coerceAtLeast(0L) % durationMilliseconds
        return (position * frameCount / durationMilliseconds).toInt()
    }
}

data class BossPresentationDefinition(
    val staticSprite: String,
    val nameResource: Int,
    val spritesByPhase: Map<BossPhase, String> = emptyMap(),
    val idleAnimation: BossSpriteAnimationDefinition? = null,
    val campaignMarkerIdleAnimation: CampaignMarkerIdleAnimationDefinition? = null,
    val walkAnimation: BossSpriteAnimationDefinition? = null,
    val attackAnimations: Map<BossAttackDirection, BossSpriteAnimationDefinition> = emptyMap(),
    val deathAnimation: BossSpriteAnimationDefinition? = null,
    val hitOverlayAnimation: BossHitOverlayAnimationDefinition? = null,
    val visualScale: Float = 1f,
    val staticArtBounds: BossArtBounds? = null,
) {
    init {
        require(visualScale > 0f)
        require(walkAnimation?.loops != false) {
            "Boss walk animations must loop"
        }
        require(attackAnimations.values.none { it.loops }) {
            "Boss attack animations must not loop"
        }
        require(deathAnimation?.loops != true) {
            "Boss death animations must not loop"
        }
    }

    fun spriteFor(phase: BossPhase): String =
        spritesByPhase[phase] ?: staticSprite

    fun attackAnimation(direction: BossAttackDirection): BossSpriteAnimationDefinition? =
        attackAnimations[direction]

    fun deathAnimation(): BossSpriteAnimationDefinition? = deathAnimation
}

object BossPresentationCatalog {
    private val ANCIENT_WAR_OAK_REFERENCE_ART_BOUNDS = BossArtBounds(
        left = 0f,
        top = 0f,
        right = 1240f / 1254f,
        bottom = 1f,
    )
    private val ANCIENT_WAR_OAK_IDLE_ANIMATION = BossSpriteAnimationDefinition(
        frameCount = 75,
        durationMilliseconds = 5_042L,
        frameWidth = 384,
        frameHeight = 384,
        referenceArtBounds = ANCIENT_WAR_OAK_REFERENCE_ART_BOUNDS,
        frameArtBounds = BossArtBounds(
            left = 80f / 384f,
            top = 67f / 384f,
            right = 308f / 384f,
            bottom = 311f / 384f,
        ),
    )
    private val LUMINOUS_MYCELIUM_SIEGE_LORD_REFERENCE_ART_BOUNDS = BossArtBounds(
        left = 283f / 1254f,
        top = 130f / 1254f,
        right = 962f / 1254f,
        bottom = 1105f / 1254f,
    )
    private val LUMINOUS_MYCELIUM_SIEGE_LORD_IDLE_ANIMATION = BossSpriteAnimationDefinition(
        frameCount = 75,
        durationMilliseconds = 5_042L,
        frameWidth = 384,
        frameHeight = 384,
        referenceArtBounds = LUMINOUS_MYCELIUM_SIEGE_LORD_REFERENCE_ART_BOUNDS,
        frameArtBounds = BossArtBounds(
            left = 87f / 384f,
            top = 39f / 384f,
            right = 295f / 384f,
            bottom = 339f / 384f,
        ),
    )
    private val LUMINOUS_MYCELIUM_SIEGE_LORD_ATTACK_LEFT_ANIMATION =
        BossSpriteAnimationDefinition(
            frameCount = 60,
            durationMilliseconds =
                BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_DURATION_MILLISECONDS,
            frameWidth = 512,
            frameHeight = 384,
            referenceArtBounds = LUMINOUS_MYCELIUM_SIEGE_LORD_REFERENCE_ART_BOUNDS,
            frameArtBounds = BossArtBounds(
                left = 192f / 512f,
                top = 114f / 384f,
                right = 347f / 512f,
                bottom = 337f / 384f,
            ),
            loops = false,
        )
    private val LUMINOUS_MYCELIUM_SIEGE_LORD_ATTACK_RIGHT_ANIMATION =
        BossSpriteAnimationDefinition(
            frameCount = 60,
            durationMilliseconds =
                BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_DURATION_MILLISECONDS,
            frameWidth = 512,
            frameHeight = 384,
            referenceArtBounds = LUMINOUS_MYCELIUM_SIEGE_LORD_REFERENCE_ART_BOUNDS,
            frameArtBounds = BossArtBounds(
                left = 165f / 512f,
                top = 114f / 384f,
                right = 319f / 512f,
                bottom = 337f / 384f,
            ),
            loops = false,
        )
    private val LUMINOUS_MYCELIUM_SIEGE_LORD_DEATH_ANIMATION =
        BossSpriteAnimationDefinition(
            frameCount = 60,
            durationMilliseconds = 4_000L,
            frameWidth = 512,
            frameHeight = 384,
            referenceArtBounds = LUMINOUS_MYCELIUM_SIEGE_LORD_REFERENCE_ART_BOUNDS,
            frameArtBounds = BossArtBounds(
                left = 178f / 512f,
                top = 114f / 384f,
                right = 333f / 512f,
                bottom = 337f / 384f,
            ),
            loops = false,
        )
    private val BURNTWOOD_WARDEN_REFERENCE_ART_BOUNDS = BossArtBounds(
        left = 129f / 1254f,
        top = 97f / 1254f,
        right = 1144f / 1254f,
        bottom = 1152f / 1254f,
    )
    private val BURNTWOOD_WARDEN_IDLE_ANIMATION = BossSpriteAnimationDefinition(
        frameCount = 60,
        durationMilliseconds = 4_000L,
        frameWidth = 512,
        frameHeight = 512,
        referenceArtBounds = BURNTWOOD_WARDEN_REFERENCE_ART_BOUNDS,
        frameArtBounds = BossArtBounds(
            left = 93f / 512f,
            top = 134f / 512f,
            right = 426f / 512f,
            bottom = 479f / 512f,
        ),
    )
    private val BOULDERBLOOM_REFERENCE_ART_BOUNDS = BossArtBounds(
        left = 12f / 1145f,
        top = 310f / 1374f,
        right = 1133f / 1145f,
        bottom = 1362f / 1374f,
    )
    private val BOULDERBLOOM_ATTACK_LEFT_ANIMATION = BossSpriteAnimationDefinition(
        frameCount = 45,
        durationMilliseconds = 3_000L,
        frameWidth = 576,
        frameHeight = 768,
        referenceArtBounds = BOULDERBLOOM_REFERENCE_ART_BOUNDS,
        frameArtBounds = BossArtBounds(
            left = 162f / 576f,
            top = 356f / 768f,
            right = 437f / 576f,
            bottom = 659f / 768f,
        ),
        loops = false,
        referenceCanvasAspect = 1145f / 1374f,
    )

    private val definitions = mapOf(
        "ancient_war_oak" to BossPresentationDefinition(
            staticSprite = "boss_ancient_war_oak_idle_fallback",
            nameResource = R.string.boss_name_ancient_war_oak,
            visualScale = 5f / 3f,
            idleAnimation = ANCIENT_WAR_OAK_IDLE_ANIMATION,
            campaignMarkerIdleAnimation = CampaignMarkerIdleAnimationDefinition(
                sequenceType = "idle",
                frameCount = ANCIENT_WAR_OAK_IDLE_ANIMATION.frameCount,
                durationMilliseconds = ANCIENT_WAR_OAK_IDLE_ANIMATION.durationMilliseconds,
                frameWidth = ANCIENT_WAR_OAK_IDLE_ANIMATION.frameWidth,
                frameHeight = ANCIENT_WAR_OAK_IDLE_ANIMATION.frameHeight,
            ),
            attackAnimations = mapOf(
                // Compact horizontal sweep to world-left with the Oak's
                // anatomical right branch-arm, visible on screen-left.
                BossAttackDirection.LEFT to BossSpriteAnimationDefinition(
                    frameCount = BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_FRAME_COUNT,
                    durationMilliseconds =
                        BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_DURATION_MILLISECONDS,
                    frameWidth = 512,
                    frameHeight = 384,
                    referenceArtBounds = ANCIENT_WAR_OAK_REFERENCE_ART_BOUNDS,
                    frameArtBounds = BossArtBounds(
                        left = 168f / 512f,
                        top = 93f / 384f,
                        right = 347f / 512f,
                        bottom = 285f / 384f,
                    ),
                    loops = false,
                ),
                // Overhead branch-hand slam towards world-right (RED side). The
                // 4:3 canvas leaves room for the raised hand; frame 0 body bounds
                // were measured with the same alpha threshold as the idle frames.
                BossAttackDirection.RIGHT to BossSpriteAnimationDefinition(
                    frameCount = BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_FRAME_COUNT,
                    durationMilliseconds =
                        BossAttackAnimationTiming.ANCIENT_WAR_OAK_UNIT_ATTACK_DURATION_MILLISECONDS,
                    frameWidth = 512,
                    frameHeight = 384,
                    referenceArtBounds = ANCIENT_WAR_OAK_REFERENCE_ART_BOUNDS,
                    frameArtBounds = BossArtBounds(
                        left = 154f / 512f,
                        top = 95f / 384f,
                        right = 335f / 512f,
                        bottom = 288f / 384f,
                    ),
                    loops = false,
                ),
            ),
            deathAnimation = BossSpriteAnimationDefinition(
                frameCount = 60,
                durationMilliseconds = 4_000L,
                frameWidth = 512,
                frameHeight = 384,
                referenceArtBounds = ANCIENT_WAR_OAK_REFERENCE_ART_BOUNDS,
                frameArtBounds = BossArtBounds(
                    left = 168f / 512f,
                    top = 93f / 384f,
                    right = 347f / 512f,
                    bottom = 285f / 384f,
                ),
                loops = false,
            ),
        ),
        "boulderbloom" to BossPresentationDefinition(
            staticSprite = "anim_boss_boulderbloom_idle_000",
            nameResource = R.string.boss_name_boulderbloom,
            campaignMarkerIdleAnimation = CampaignMarkerIdleAnimationDefinition(
                sequenceType = "campaign_idle",
                frameCount = 32,
                durationMilliseconds = 4_000L,
                frameWidth = 480,
                frameHeight = 480,
            ),
            walkAnimation = BossSpriteAnimationDefinition(
                frameCount = 32,
                durationMilliseconds = 4_000L,
                frameWidth = 480,
                frameHeight = 576,
                referenceArtBounds = BOULDERBLOOM_REFERENCE_ART_BOUNDS,
                frameArtBounds = BossArtBounds(
                    left = 49f / 480f,
                    top = 186f / 576f,
                    right = 430f / 480f,
                    bottom = 543f / 576f,
                ),
                referenceCanvasAspect = 1145f / 1374f,
            ),
            attackAnimations = mapOf(
                BossAttackDirection.LEFT to BOULDERBLOOM_ATTACK_LEFT_ANIMATION,
            ),
            visualScale = 1.29f,
        ),
        "burntwood_warden" to BossPresentationDefinition(
            staticSprite = "anim_boss_burntwood_warden_idle_000",
            nameResource = R.string.boss_name_burntwood_warden,
            idleAnimation = BURNTWOOD_WARDEN_IDLE_ANIMATION,
        ),
        "copperwood_final_boss" to BossPresentationDefinition(
            staticSprite = "anim_boss_copperwood_final_boss_idle_000",
            nameResource = R.string.boss_name_copperwood_final_boss,
        ),
        "copperwood_siege_lord" to BossPresentationDefinition(
            staticSprite = "anim_boss_copperwood_siege_lord_idle_000",
            nameResource = R.string.boss_name_copperwood_siege_lord,
        ),
        "luminous_mycelium_siege_lord" to BossPresentationDefinition(
            staticSprite = "anim_boss_luminous_mycelium_siege_lord_idle_000",
            nameResource = R.string.boss_name_luminous_mycelium_siege_lord,
            idleAnimation = LUMINOUS_MYCELIUM_SIEGE_LORD_IDLE_ANIMATION,
            visualScale = 720f /
                (432f * LUMINOUS_MYCELIUM_SIEGE_LORD_REFERENCE_ART_BOUNDS.height),
            staticArtBounds = LUMINOUS_MYCELIUM_SIEGE_LORD_REFERENCE_ART_BOUNDS,
            attackAnimations = mapOf(
                BossAttackDirection.LEFT to LUMINOUS_MYCELIUM_SIEGE_LORD_ATTACK_LEFT_ANIMATION,
                BossAttackDirection.RIGHT to LUMINOUS_MYCELIUM_SIEGE_LORD_ATTACK_RIGHT_ANIMATION,
            ),
            deathAnimation = LUMINOUS_MYCELIUM_SIEGE_LORD_DEATH_ANIMATION,
            hitOverlayAnimation = BossHitOverlayAnimationDefinition(
                sequenceType = "hit_overlay",
                frameCount = 12,
                durationMilliseconds = 500L,
                frameWidth = 512,
                frameHeight = 512,
                canvasSizeToUnitSpriteHeight = 1.8f,
                startAttackFrameIndex = 24,
            ),
        ),
        "frozen_troll" to BossPresentationDefinition(
            staticSprite = "anim_boss_frozen_troll_idle_000",
            nameResource = R.string.boss_name_frozen_troll,
        ),
        "old_yeti_sovereign" to BossPresentationDefinition(
            staticSprite = "anim_boss_old_yeti_sovereign_idle_000",
            nameResource = R.string.boss_name_old_yeti_sovereign,
        ),
        "scorchbound_king" to BossPresentationDefinition(
            staticSprite = "anim_boss_scorchbound_king_idle_000",
            nameResource = R.string.boss_name_scorchbound_king,
        ),
        "thorncrown" to BossPresentationDefinition(
            staticSprite = "anim_boss_thorncrown_idle_000",
            nameResource = R.string.boss_name_thorncrown,
        ),
    )

    fun definition(presentationKey: String): BossPresentationDefinition =
        definitions[presentationKey]
            ?: error("No boss presentation is registered for '$presentationKey'")

    fun idleFrameSpriteName(presentationKey: String, frameIndex: Int): String {
        val animation = definition(presentationKey).idleAnimation
            ?: error("No boss idle animation is registered for '$presentationKey'")
        require(frameIndex in 0 until animation.frameCount) {
            "Boss idle frame index $frameIndex is outside 0 until ${animation.frameCount}"
        }
        return "anim_boss_${presentationKey}_idle_${frameIndex.toString().padStart(3, '0')}"
    }

    fun campaignMarkerIdleFrameSpriteName(presentationKey: String, frameIndex: Int): String {
        val animation = definition(presentationKey).campaignMarkerIdleAnimation
            ?: error("No campaign marker idle animation is registered for '$presentationKey'")
        require(frameIndex in 0 until animation.frameCount) {
            "Campaign marker idle frame index $frameIndex is outside 0 until ${animation.frameCount}"
        }
        return "anim_boss_${presentationKey}_${animation.sequenceType}_" +
            frameIndex.toString().padStart(3, '0')
    }

    fun walkFrameSpriteName(presentationKey: String, frameIndex: Int): String {
        val animation = definition(presentationKey).walkAnimation
            ?: error("No boss walk animation is registered for '$presentationKey'")
        require(frameIndex in 0 until animation.frameCount) {
            "Boss walk frame index $frameIndex is outside 0 until ${animation.frameCount}"
        }
        return "anim_boss_${presentationKey}_walk_${frameIndex.toString().padStart(3, '0')}"
    }

    fun attackFrameSpriteName(
        presentationKey: String,
        direction: BossAttackDirection,
        frameIndex: Int,
    ): String {
        val animation = definition(presentationKey).attackAnimation(direction)
            ?: error("No boss $direction attack animation is registered for '$presentationKey'")
        require(frameIndex in 0 until animation.frameCount) {
            "Boss attack frame index $frameIndex is outside 0 until ${animation.frameCount}"
        }
        val suffix = direction.name.lowercase()
        return "anim_boss_${presentationKey}_attack_${suffix}_${frameIndex.toString().padStart(3, '0')}"
    }

    fun deathFrameSpriteName(presentationKey: String, frameIndex: Int): String {
        val animation = definition(presentationKey).deathAnimation()
            ?: error("No boss death animation is registered for '$presentationKey'")
        require(frameIndex in 0 until animation.frameCount) {
            "Boss death frame index $frameIndex is outside 0 until ${animation.frameCount}"
        }
        return "anim_boss_${presentationKey}_death_${frameIndex.toString().padStart(3, '0')}"
    }

    fun hitOverlayFrameSpritePrefix(presentationKey: String): String {
        val animation = definition(presentationKey).hitOverlayAnimation
            ?: error("No boss hit overlay animation is registered for '$presentationKey'")
        return "anim_boss_${presentationKey}_${animation.sequenceType}"
    }

    fun hitOverlayFrameSpriteName(presentationKey: String, frameIndex: Int): String {
        val animation = definition(presentationKey).hitOverlayAnimation
            ?: error("No boss hit overlay animation is registered for '$presentationKey'")
        require(frameIndex in 0 until animation.frameCount) {
            "Boss hit overlay frame index $frameIndex is outside 0 until ${animation.frameCount}"
        }
        return "${hitOverlayFrameSpritePrefix(presentationKey)}_" +
            frameIndex.toString().padStart(3, '0')
    }
}
