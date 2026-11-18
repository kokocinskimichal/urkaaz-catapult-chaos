package com.urkaaaz.ui

data class BossHitOverlayAnimationFrame(
    val eventId: String,
    val targetId: String,
    val presentationKey: String,
    val x: Float,
    val y: Float,
    val frameIndex: Int,
)

data class BossHitOverlayPresentationFrame(
    val effects: List<BossHitOverlayAnimationFrame> = emptyList(),
)

class BossHitOverlayPresentationClock {
    private data class ActiveHit(
        var effect: BossHitEffectRenderState,
        var elapsedMilliseconds: Long = 0L,
    )

    private val activeHits = linkedMapOf<String, ActiveHit>()
    private val seenEventIds = mutableSetOf<String>()
    private var initialized = false
    private var matchId: String? = null
    private var matchGeneration = 0L
    private var matchStartEventId: String? = null
    private var lastUpdateMilliseconds: Long? = null
    private var wasPaused = false

    fun update(state: RenderState, nowMilliseconds: Long): BossHitOverlayPresentationFrame {
        val reset = !initialized ||
            state.matchId != matchId ||
            state.matchGeneration != matchGeneration ||
            (
                state.matchStartEventId != null &&
                    state.matchStartEventId != matchStartEventId
                )
        if (reset) {
            clearRuntimeState()
            initialized = true
            matchId = state.matchId
            matchGeneration = state.matchGeneration
        }
        state.matchStartEventId?.let { matchStartEventId = it }

        val elapsed = if (
            !reset &&
            !state.isPaused &&
            !wasPaused &&
            lastUpdateMilliseconds != null
        ) {
            (nowMilliseconds - requireNotNull(lastUpdateMilliseconds)).coerceAtLeast(0L)
        } else {
            0L
        }
        if (elapsed > 0L) {
            activeHits.values.forEach { it.elapsedMilliseconds += elapsed }
        }

        activeHits.entries.removeAll { (_, active) ->
            val animation = BossPresentationCatalog
                .definition(active.effect.presentationKey)
                .hitOverlayAnimation
            animation == null || active.elapsedMilliseconds >= animation.durationMilliseconds
        }
        state.bossHitEffects.forEach { effect ->
            if (
                seenEventIds.add(effect.eventId) &&
                BossPresentationCatalog.definition(effect.presentationKey).hitOverlayAnimation != null
            ) {
                activeHits[effect.eventId] = ActiveHit(effect)
            }
        }

        lastUpdateMilliseconds = nowMilliseconds
        wasPaused = state.isPaused

        return BossHitOverlayPresentationFrame(
            effects = activeHits.values.mapNotNull { active ->
                val animation = BossPresentationCatalog
                    .definition(active.effect.presentationKey)
                    .hitOverlayAnimation ?: return@mapNotNull null
                BossHitOverlayAnimationFrame(
                    eventId = active.effect.eventId,
                    targetId = active.effect.targetId,
                    presentationKey = active.effect.presentationKey,
                    x = active.effect.x,
                    y = active.effect.y,
                    frameIndex = animation.frameIndex(active.elapsedMilliseconds),
                )
            },
        )
    }

    fun clear() {
        clearRuntimeState()
        initialized = false
        matchId = null
        matchGeneration = 0L
        matchStartEventId = null
    }

    private fun clearRuntimeState() {
        activeHits.clear()
        seenEventIds.clear()
        lastUpdateMilliseconds = null
        wasPaused = false
        matchStartEventId = null
    }
}
