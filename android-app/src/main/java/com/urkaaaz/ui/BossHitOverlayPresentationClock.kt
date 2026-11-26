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
        val displayDurationMilliseconds: Long,
    )

    private data class PendingAttack(
        val eventId: String,
        val presentationKey: String,
        val targetIds: MutableSet<String>,
        val startAtMilliseconds: Long,
        val displayDurationMilliseconds: Long,
        var elapsedMilliseconds: Long = 0L,
    )

    private val activeHits = linkedMapOf<String, ActiveHit>()
    private val seenEventIds = mutableSetOf<String>()
    private val anticipatedTargetIds = mutableSetOf<String>()
    private var initialized = false
    private var matchId: String? = null
    private var matchGeneration = 0L
    private var matchStartEventId: String? = null
    private var lastUpdateMilliseconds: Long? = null
    private var lastBossAttackEventId: String? = null
    private var pendingAttack: PendingAttack? = null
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
            pendingAttack?.let { it.elapsedMilliseconds += elapsed }
        }

        val attack = state.bossAttack
        if (attack != null && attack.eventId != lastBossAttackEventId) {
            lastBossAttackEventId = attack.eventId
            anticipatedTargetIds.clear()
            pendingAttack = pendingAttack(state, attack)
        }
        schedulePendingAttack(state)

        state.bossHitEffects.forEach { effect ->
            if (seenEventIds.add(effect.eventId)) {
                pendingAttack?.let { pending ->
                    if (pending.targetIds.remove(effect.targetId) && pending.targetIds.isEmpty()) {
                        pendingAttack = null
                    }
                }
                if (!anticipatedTargetIds.remove(effect.targetId)) {
                    val animation = BossPresentationCatalog
                        .definition(effect.presentationKey)
                        .hitOverlayAnimation ?: return@forEach
                    activeHits[effect.eventId] = ActiveHit(
                        effect = effect,
                        displayDurationMilliseconds = animation.durationMilliseconds,
                    )
                }
            }
        }

        activeHits.entries.removeAll { (_, active) ->
            active.elapsedMilliseconds >= active.displayDurationMilliseconds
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

    private fun pendingAttack(
        state: RenderState,
        attack: BossAttackRenderState,
    ): PendingAttack? {
        val boss = state.boss?.takeIf { it.entityId == attack.bossId } ?: return null
        if (attack.targetIds.isEmpty()) return null
        val definition = BossPresentationCatalog.definition(boss.presentationKey)
        val overlayAnimation = definition.hitOverlayAnimation ?: return null
        val attackAnimation = definition.attackAnimation(attack.direction) ?: return null
        val impactMilliseconds = attack.impactDelayMilliseconds
        if (impactMilliseconds <= 0L) return null
        val startFrameIndex = overlayAnimation.startAttackFrameIndex
            .coerceIn(0, attackAnimation.frameCount - 1)
        val startAtMilliseconds =
            attackAnimation.durationMilliseconds * startFrameIndex / attackAnimation.frameCount
        if (startAtMilliseconds >= impactMilliseconds) return null
        return PendingAttack(
            eventId = attack.eventId,
            presentationKey = boss.presentationKey,
            targetIds = attack.targetIds.toMutableSet(),
            startAtMilliseconds = startAtMilliseconds,
            displayDurationMilliseconds = impactMilliseconds - startAtMilliseconds,
        )
    }

    private fun schedulePendingAttack(state: RenderState) {
        val pending = pendingAttack ?: return
        if (pending.elapsedMilliseconds < pending.startAtMilliseconds) return
        if (
            BossPresentationCatalog.definition(pending.presentationKey).hitOverlayAnimation == null
        ) {
            pendingAttack = null
            return
        }
        val elapsed = pending.elapsedMilliseconds - pending.startAtMilliseconds
        if (elapsed < pending.displayDurationMilliseconds) {
            pending.targetIds.forEach { targetId ->
                val unit = state.units.firstOrNull {
                    it.entityId == targetId && it.health > 0
                } ?: return@forEach
                val eventId = "boss-attack-${pending.eventId}:$targetId"
                if (seenEventIds.add(eventId)) {
                    activeHits[eventId] = ActiveHit(
                        effect = BossHitEffectRenderState(
                            eventId = eventId,
                            targetId = targetId,
                            presentationKey = pending.presentationKey,
                            x = unit.x,
                            y = unit.y,
                        ),
                        elapsedMilliseconds = elapsed,
                        displayDurationMilliseconds = pending.displayDurationMilliseconds,
                    )
                    anticipatedTargetIds += targetId
                }
            }
        }
        pendingAttack = null
    }

    fun clear() {
        clearRuntimeState()
        initialized = false
        matchId = null
        matchGeneration = 0L
        matchStartEventId = null
        lastBossAttackEventId = null
    }

    private fun clearRuntimeState() {
        activeHits.clear()
        seenEventIds.clear()
        anticipatedTargetIds.clear()
        pendingAttack = null
        lastUpdateMilliseconds = null
        lastBossAttackEventId = null
        wasPaused = false
        matchStartEventId = null
    }
}
