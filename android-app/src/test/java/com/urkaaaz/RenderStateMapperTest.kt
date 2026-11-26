package com.urkaaaz

import com.urkaaaz.contracts.MatchPhase
import com.urkaaaz.contracts.BossArchetype
import com.urkaaaz.contracts.BossPhase
import com.urkaaaz.contracts.BossSnapshot
import com.urkaaaz.contracts.MatchSnapshot
import com.urkaaaz.contracts.MatchStatus
import com.urkaaaz.contracts.EntityId
import com.urkaaaz.contracts.EventId
import com.urkaaaz.contracts.EffectSnapshot
import com.urkaaaz.contracts.FortressSnapshot
import com.urkaaaz.contracts.FortressPlacement
import com.urkaaaz.contracts.InitialCameraAnchor
import com.urkaaaz.contracts.MatchEvent
import com.urkaaaz.contracts.MatchId
import com.urkaaaz.contracts.MapDefinition
import com.urkaaaz.contracts.MapDecoration
import com.urkaaaz.contracts.MapGenerationMetadata
import com.urkaaaz.contracts.MapWorldDimensions
import com.urkaaaz.contracts.TerrainProfile
import com.urkaaaz.contracts.TerrainSample
import com.urkaaaz.contracts.ProjectileSnapshot
import com.urkaaaz.contracts.RelicSize
import com.urkaaaz.contracts.ResourceSnapshot
import com.urkaaaz.contracts.RunicBastionSnapshot
import com.urkaaaz.contracts.Team
import com.urkaaaz.contracts.WindSnapshot
import com.urkaaaz.ui.RenderStateMapper
import com.urkaaaz.ui.CombatFeedbackRenderState
import com.urkaaaz.ui.BossAttackDirection
import org.junit.Test
import org.junit.Assert.assertEquals

class RenderStateMapperTest {
    @Test
    fun mapperExposesOnlyPresentationValuesFromSnapshot() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                status = MatchStatus.RUNNING,
                phase = MatchPhase.PLAYER_TURN,
                activeTeam = Team.BLUE,
                gameplaySpeedMultiplier = 1.2f,
            ),
        )

        assertEquals("RUNNING", state.statusLabel)
        assertEquals("PLAYER_TURN", state.phaseLabel)
        assertEquals("BLUE", state.activeTeamLabel)
        assertEquals(1.2f, state.gameplaySpeedMultiplier)
        assertEquals(0, state.projectileCount)
        assertEquals("GREEN_FRONTIER", state.terrainBiome)
        assertEquals(0, state.projectiles.size)
        assertEquals(0, state.windStrength.toInt())
        assertEquals(null, state.impact)
        assertEquals(null, state.outcomeLabel)
        assertEquals(0f, state.playerReloadRemainingSeconds)
        assertEquals(0f, state.enemyReloadRemainingSeconds)
        assertEquals(false, state.playerProjectileActive)
    }

    @Test
    fun mapperExposesElapsedTimeAndWindDirectionForHud() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                remainingMilliseconds = 125_000L,
                wind = WindSnapshot(direction = -1f, strength = 0.8f),
            ),
        )

        assertEquals(125_000L, state.matchTimeRemainingMilliseconds)
        assertEquals(-1f, state.windDirection)
        assertEquals(0.8f, state.windStrength)
    }

    @Test
    fun mapperExposesPlayerManaAndFortressShieldHealth() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                fortresses = listOf(
                    FortressSnapshot(
                        entityId = EntityId("blue-fortress"),
                        team = Team.BLUE,
                        health = 500,
                        maxHealth = 500,
                        shieldHealth = 65,
                        shieldMaxHealth = 150,
                    ),
                ),
                resourcesByTeam = mapOf(Team.BLUE to ResourceSnapshot(mana = 20)),
            ),
        )

        assertEquals(20, state.playerMana)
        assertEquals(65, state.blueFortressShieldHealth)
        assertEquals(150, state.blueFortressShieldMaxHealth)
        assertEquals(null, state.redFortressShieldHealth)
    }

    @Test
    fun mapperExposesRunicBastionHealthAndWorldGeometry() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                runicBastions = listOf(
                    RunicBastionSnapshot(
                        entityId = EntityId("blue-runic-bastion-1"),
                        team = Team.BLUE,
                        centerX = 550f,
                        foundationY = 500f,
                        health = 180,
                        maxHealth = 360,
                    ),
                ),
            ),
        )

        assertEquals(setOf("RUNIC_BASTION"), state.activeSpellTypes)
        assertEquals(180, state.blueRunicBastionHealth)
        assertEquals(360, state.blueRunicBastionMaxHealth)
        assertEquals(1, state.runicBastions.size)
        assertEquals(380f, state.runicBastions.single().centerY)
    }

    @Test
    fun mapperPassesBossHealthPhaseAndDamageTotalsToPresentation() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                boss = BossSnapshot(
                    entityId = EntityId("boss-oak"),
                    profileId = "boss.central-ancient-war-oak.level-05",
                    presentationKey = "ancient_war_oak",
                    archetype = BossArchetype.CENTRAL_OBJECTIVE,
                    phase = BossPhase.IDLE,
                    x = 3_600f,
                    groundY = 3_200f,
                    collisionWidth = 1_440f,
                    collisionHeight = 2_016f,
                    health = 8_000,
                    maxHealth = 12_000,
                    blueDamage = 2_500,
                    redDamage = 1_500,
                ),
            ),
        )

        assertEquals(8_000, state.boss?.health)
        assertEquals(BossPhase.IDLE, state.boss?.phase)
        assertEquals(BossArchetype.CENTRAL_OBJECTIVE, state.boss?.archetype)
        assertEquals(2_500, state.boss?.blueDamage)
        assertEquals(1_500, state.boss?.redDamage)
    }

    @Test
    fun mapperConvertsBossAttackTargetTeamToPresentationDirection() {
        val matchId = MatchId("boss-attack-direction-match")
        val snapshot = MatchSnapshot(matchId = matchId)

        fun attackFor(team: Team) = RenderStateMapper.map(
            snapshot,
            listOf(
                MatchEvent.BossUnitAttackStarted(
                    eventId = EventId("boss-attack-${team.name}"),
                    matchId = matchId,
                    simulationTimeMilliseconds = 1L,
                    bossId = EntityId("boss-oak"),
                    targetTeam = team,
                    targetIds = listOf(EntityId("target-${team.name.lowercase()}")),
                    impactDelayMilliseconds = 1_234L,
                ),
            ),
        ).bossAttack

        val blueAttack = attackFor(Team.BLUE)
        val redAttack = attackFor(Team.RED)
        assertEquals(BossAttackDirection.LEFT, blueAttack?.direction)
        assertEquals(BossAttackDirection.RIGHT, redAttack?.direction)
        assertEquals(listOf("target-blue"), blueAttack?.targetIds)
        assertEquals(listOf("target-red"), redAttack?.targetIds)
        assertEquals(1_234L, blueAttack?.impactDelayMilliseconds)
    }

    @Test
    fun mapperCreatesHitOverlaysForEveryDamagedUnitHitByTheLuminousSiegeLord() {
        val matchId = MatchId("boss-hit-overlay-match")
        val bossId = EntityId("luminous-siege-lord")
        val targetA = EntityId("target-a")
        val targetB = EntityId("target-b")
        val snapshot = MatchSnapshot(
            matchId = matchId,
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
        val events = listOf(
            MatchEvent.BossAttackHit(
                eventId = EventId("boss-hit-a"),
                matchId = matchId,
                simulationTimeMilliseconds = 1_000L,
                bossId = bossId,
                targetId = targetA,
                amount = 25,
            ),
            MatchEvent.DamageApplied(
                eventId = EventId("damage-a"),
                matchId = matchId,
                simulationTimeMilliseconds = 1_000L,
                targetId = targetA,
                amount = 25,
                x = 1_250f,
                y = 420f,
                targetLayer = "UNIT",
            ),
            MatchEvent.BossAttackHit(
                eventId = EventId("boss-hit-b"),
                matchId = matchId,
                simulationTimeMilliseconds = 1_000L,
                bossId = bossId,
                targetId = targetB,
                amount = 30,
            ),
            MatchEvent.DamageApplied(
                eventId = EventId("damage-b"),
                matchId = matchId,
                simulationTimeMilliseconds = 1_000L,
                targetId = targetB,
                amount = 30,
                x = 1_600f,
                y = 460f,
                targetLayer = "UNIT",
            ),
            MatchEvent.BossAttackHit(
                eventId = EventId("other-boss-hit"),
                matchId = matchId,
                simulationTimeMilliseconds = 1_000L,
                bossId = EntityId("other-boss"),
                targetId = EntityId("target-c"),
                amount = 20,
            ),
        )

        val effects = RenderStateMapper.map(snapshot, events).bossHitEffects

        assertEquals(listOf("target-a", "target-b"), effects.map { it.targetId })
        assertEquals(listOf("boss-hit-a", "boss-hit-b"), effects.map { it.eventId })
        assertEquals(listOf(1_250f, 1_600f), effects.map { it.x })
        assertEquals(listOf(420f, 460f), effects.map { it.y })
        assertEquals(
            setOf("luminous_mycelium_siege_lord"),
            effects.map { it.presentationKey }.toSet(),
        )
    }

    @Test
    fun mapperRoutesShieldHitToFortressTeam() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                matchId = MatchId("match-1"),
                fortresses = listOf(
                    FortressSnapshot(
                        entityId = EntityId("blue-fortress"),
                        team = Team.BLUE,
                        health = 500,
                        maxHealth = 500,
                        shieldHealth = 150,
                        shieldMaxHealth = 150,
                    ),
                    FortressSnapshot(
                        entityId = EntityId("red-fortress"),
                        team = Team.RED,
                        health = 500,
                        maxHealth = 500,
                        shieldHealth = 70,
                        shieldMaxHealth = 150,
                    ),
                ),
            ),
            events = listOf(
                MatchEvent.ShieldDamaged(
                    eventId = EventId("shield-hit-1"),
                    matchId = MatchId("match-1"),
                    simulationTimeMilliseconds = 100L,
                    fortressId = EntityId("red-fortress"),
                    projectileId = EntityId("projectile-1"),
                    amount = 10,
                    remainingHealth = 70,
                    x = 6000f,
                    y = 2000f,
                ),
            ),
        )

        assertEquals(
            listOf("shield-hit-1" to "RED"),
            state.fortressShieldHits.map { it.eventId to it.teamLabel },
        )
    }

    @Test
    fun mapperResolvesFortressFeedbackByEntityAndTypedTeam() {
        val state = RenderStateMapper.map(
            snapshot = MatchSnapshot(
                fortresses = listOf(
                    FortressSnapshot(
                        entityId = EntityId("red-named-blue-fortress"),
                        team = Team.BLUE,
                        health = 500,
                        maxHealth = 500,
                        x = 1_200f,
                    ),
                    FortressSnapshot(
                        entityId = EntityId("blue-named-red-fortress"),
                        team = Team.RED,
                        health = 500,
                        maxHealth = 500,
                        x = 6_400f,
                    ),
                ),
            ),
            events = listOf(
                MatchEvent.AttackHit(
                    eventId = EventId("attack-hit"),
                    matchId = MatchId("typed-fortress-target"),
                    simulationTimeMilliseconds = 1L,
                    attackerId = EntityId("attacker"),
                    targetId = EntityId("blue-named-red-fortress"),
                    attackType = "MELEE",
                    attackCycleId = 1L,
                    baseDamage = 10,
                    rolledDamage = 10,
                    synergyCount = 1,
                    synergyMultiplier = 1f,
                    finalDamage = 10,
                ),
            ),
        )

        assertEquals(6_400f, state.combatFeedback.single().x)
    }

    @Test
    fun mapperPreservesProjectileIdentityForIndependentTrails() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                projectiles = listOf(
                    ProjectileSnapshot(
                        entityId = EntityId("projectile-42"),
                        firedBy = Team.BLUE,
                        ammunitionType = "ROCK",
                        x = 120f,
                        y = 648f,
                        velocityX = 100f,
                        velocityY = -100f,
                        collisionRadius = 14f,
                    ),
                ),
            ),
        )

        assertEquals("projectile-42", state.projectiles.single().projectileId)
        assertEquals(14f, state.projectiles.single().collisionRadius)
    }

    @Test
    fun mapperExposesAllFireRainSplitsAndActiveEffects() {
        val matchId = MatchId("fire-rain-match")
        val firstSplit = MatchEvent.ProjectileSplit(
            eventId = EventId("split-1"),
            matchId = matchId,
            simulationTimeMilliseconds = 1_000L,
            projectileId = EntityId("container-1"),
            fragmentProjectileIds = listOf(EntityId("fragment-1"), EntityId("fragment-2")),
            ammunitionType = "FIRE_RAIN",
            x = 1_200f,
            y = 700f,
        )
        val secondSplit = firstSplit.copy(
            eventId = EventId("split-2"),
            projectileId = EntityId("container-2"),
            fragmentProjectileIds = listOf(EntityId("fragment-3"), EntityId("fragment-4")),
        )
        val ignoredSplit = firstSplit.copy(
            eventId = EventId("other-ammunition-split"),
            ammunitionType = "ROCK",
        )
        val state = RenderStateMapper.map(
            snapshot = MatchSnapshot(
                matchId = matchId,
                effects = listOf(
                    EffectSnapshot(
                        effectType = "FIRE_RAIN",
                        remainingMilliseconds = 2_500L,
                        effectId = EntityId("fire-1"),
                        sourceProjectileId = EntityId("fragment-1"),
                        x = 1_400f,
                        y = 800f,
                        radius = 68f,
                    ),
                    EffectSnapshot(
                        effectType = "FIRE_RAIN",
                        remainingMilliseconds = 1_700L,
                        effectId = EntityId("fire-2"),
                        sourceProjectileId = EntityId("fragment-2"),
                        x = 1_600f,
                        y = 820f,
                        radius = 68f,
                    ),
                    EffectSnapshot(
                        effectType = "PLAGUE_CAULDRON",
                        remainingMilliseconds = 5_000L,
                        effectId = EntityId("plague-1"),
                        sourceProjectileId = EntityId("plague-projectile"),
                        x = 1_800f,
                        y = 840f,
                        radius = 300f,
                    ),
                ),
            ),
            events = listOf(firstSplit, ignoredSplit, secondSplit),
        )

        assertEquals("fire-rain-match", state.matchId)
        assertEquals(
            listOf("split-1", "split-2"),
            state.fireRainSplits.map { it.eventId },
        )
        assertEquals("container-1", state.fireRainSplits.first().projectileId)
        assertEquals(listOf("fragment-1", "fragment-2"), state.fireRainSplits.first().fragmentProjectileIds)
        assertEquals(listOf("fire-1", "fire-2"), state.fireRainEffects.map { it.effectId })
        assertEquals(68f, state.fireRainEffects.first().radius)
        assertEquals("plague-1", state.plagueCauldronEffects.single().effectId)
        assertEquals("plague-projectile", state.plagueCauldronEffects.single().sourceProjectileId)
        assertEquals(300f, state.plagueCauldronEffects.single().radius)
    }

    @Test
    fun mapperUsesMatchStartedEventAsPresentationGeneration() {
        val matchId = MatchId("restartable-match")
        val eventId = EventId("match-start-2")
        val state = RenderStateMapper.map(
            snapshot = MatchSnapshot(matchId = matchId),
            events = listOf(
                MatchEvent.MatchStarted(
                    eventId = eventId,
                    matchId = matchId,
                    simulationTimeMilliseconds = 0L,
                    randomSeed = 7L,
                ),
            ),
        )

        assertEquals("restartable-match", state.matchId)
        assertEquals("match-start-2", state.matchStartEventId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mapperRejectsFireRainEffectWithoutStableId() {
        RenderStateMapper.map(
            MatchSnapshot(
                effects = listOf(
                    EffectSnapshot(
                        effectType = "FIRE_RAIN",
                        remainingMilliseconds = 1_000L,
                    ),
                ),
            ),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun mapperRejectsPlagueEffectWithoutItsSourceProjectileId() {
        RenderStateMapper.map(
            MatchSnapshot(
                effects = listOf(
                    EffectSnapshot(
                        effectType = "PLAGUE_CAULDRON",
                        remainingMilliseconds = 1_000L,
                        effectId = EntityId("plague-effect"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun mapperPlacesEntityImpactAtCollisionCoordinates() {
        val impactX = 2_910f
        val impactY = 1_340f
        val state = RenderStateMapper.map(
            snapshot = MatchSnapshot(),
            events = listOf(
                MatchEvent.ProjectileHitEntity(
                    eventId = EventId("impact-1"),
                    matchId = MatchId("match-1"),
                    simulationTimeMilliseconds = 1_000L,
                    projectileId = EntityId("blue-projectile"),
                    targetId = EntityId("red-fortress"),
                    ammunitionType = "ROCK",
                    targetLayer = "FORTRESS",
                    x = impactX,
                    y = impactY,
                ),
            ),
        )

        assertEquals(impactX, state.impact?.x)
        assertEquals(impactY, state.impact?.y)
    }

    @Test
    fun mapperPlacesPlagueTerrainImpactAtItsLingeringEffectCoordinates() {
        val projectileId = EntityId("plague-projectile")
        val impactX = 2_910f
        val impactY = 1_340f
        val state = RenderStateMapper.map(
            snapshot = MatchSnapshot(
                effects = listOf(
                    EffectSnapshot(
                        effectType = "PLAGUE_CAULDRON",
                        remainingMilliseconds = 6_000L,
                        effectId = EntityId("plague-effect"),
                        sourceProjectileId = projectileId,
                        x = impactX,
                        y = impactY,
                        radius = 300f,
                    ),
                ),
            ),
            events = listOf(
                MatchEvent.ProjectileHitTerrain(
                    eventId = EventId("plague-impact"),
                    matchId = MatchId("match-1"),
                    simulationTimeMilliseconds = 1_000L,
                    projectileId = projectileId,
                    ammunitionType = "PLAGUE_CAULDRON",
                ),
            ),
        )

        assertEquals(impactX, state.impact?.x)
        assertEquals(impactY, state.impact?.y)
        assertEquals(300f, state.impact?.radius)
        assertEquals("plague-projectile", state.impact?.projectileId)
    }

    @Test
    fun mapperUsesFortressCoordinatesFromSimulationSnapshot() {
        val state = RenderStateMapper.map(
            MatchSnapshot(
                fortresses = listOf(
                    FortressSnapshot(
                        EntityId("blue-fortress"),
                        Team.BLUE,
                        health = 500,
                        maxHealth = 500,
                        x = 160f,
                        foundationY = 432f,
                    ),
                    FortressSnapshot(
                        EntityId("red-fortress"),
                        Team.RED,
                        health = 500,
                        maxHealth = 500,
                        x = 840f,
                        foundationY = 432f,
                    ),
                ),
            ),
        )

        assertEquals(160f, state.blueFortressX)
        assertEquals(840f, state.redFortressX)
        assertEquals(432f, state.blueFortressFoundationY)
        assertEquals(432f, state.redFortressFoundationY)
    }

    @Test
    fun mapperExposesCombatFeedbackFromAttackEvents() {
        val attacker = EntityId("blue-defender-1")
        val target = EntityId("red-defender-1")
        val snapshot = MatchSnapshot(
            units = listOf(
                com.urkaaaz.contracts.UnitSnapshot(
                    entityId = target,
                    team = Team.RED,
                    unitType = "DEFENDER",
                    x = 820f,
                    y = 468f,
                    health = 200,
                    maxHealth = 260,
                ),
            ),
        )
        val event = com.urkaaaz.contracts.MatchEvent.AttackHit(
            eventId = com.urkaaaz.contracts.EventId("attack-hit"),
            matchId = com.urkaaaz.contracts.MatchId("combat"),
            simulationTimeMilliseconds = 500L,
            attackerId = attacker,
            targetId = target,
            attackType = "MELEE",
            attackCycleId = 1L,
            baseDamage = 30,
            rolledDamage = 32,
            synergyCount = 2,
            synergyMultiplier = 1.35f,
            finalDamage = 43,
        )

        val feedback = RenderStateMapper.map(snapshot, listOf(event)).combatFeedback.single()

        assertEquals(CombatFeedbackRenderState.Kind.DAMAGE, feedback.kind)
        assertEquals(820f, feedback.x)
        assertEquals(43, feedback.amount)
        assertEquals(1.35f, feedback.synergyMultiplier)
    }

    @Test
    fun mapperExposesTypedVisualMapDecorations() {
        val snapshot = MatchSnapshot(
            mapDefinition = MapDefinition(
                schemaVersion = 1,
                mapId = "render-map",
                biome = "green_frontier",
                world = MapWorldDimensions(7_200, 4_800),
                terrain = TerrainProfile(
                    sampleStep = 40f,
                    samples = listOf(
                        TerrainSample(0f, 50f),
                        TerrainSample(40f, 55f),
                        TerrainSample(7_200f, 60f),
                    ),
                ),
                protectedTerrainZones = emptyList(),
                fortresses = listOf(
                    FortressPlacement(
                        owner = Team.BLUE,
                        x = 520f,
                        foundationHeight = 3_180f,
                        halfWidth = 470.4f,
                        assetKey = "fortress_blue",
                        hitboxProfile = "alpha_bounds",
                        protectedZoneId = "blue-foundation",
                    ),
                    FortressPlacement(
                        owner = Team.RED,
                        x = 6_680f,
                        foundationHeight = 3_180f,
                        halfWidth = 470.4f,
                        assetKey = "fortress_red",
                        hitboxProfile = "alpha_bounds",
                        protectedZoneId = "red-foundation",
                    ),
                ),
                decorations = listOf(
                    MapDecoration(
                        id = "tree-1",
                        x = 40f,
                        y = 55f,
                        assetKey = "terrain_green_frontier_tree_00",
                        scale = 1f,
                        rotationDegrees = 0f,
                    ),
                    MapDecoration(
                        id = "relic-1",
                        x = 60f,
                        y = 100f,
                        assetKey = "relic.green_frontier.small.1",
                        scale = 1f,
                        rotationDegrees = 0f,
                        relicSize = RelicSize.SMALL,
                    ),
                ),
                generationMetadata = MapGenerationMetadata(
                    seed = 3L,
                    generatorVersion = "test",
                ),
                initialCameraAnchor = InitialCameraAnchor.ENEMY_FORTRESS,
                initialCameraZoom = 1.3f,
            ),
        )

        val state = RenderStateMapper.map(snapshot)

        assertEquals("terrain_green_frontier_tree_00", state.mapObjects.first().assetKey)
        assertEquals("SMALL", state.mapObjects[1].relicSize)
        assertEquals(76f, state.mapObjects[1].relicRenderSize)
        assertEquals(520f, state.blueFortressX)
        assertEquals(3_180f, state.blueFortressFoundationY)
        assertEquals(6_680f, state.redFortressX)
        assertEquals(3_180f, state.redFortressFoundationY)
        assertEquals(InitialCameraAnchor.ENEMY_FORTRESS, state.initialCameraAnchor)
        assertEquals(1.3f, state.initialCameraZoom)
    }
}
