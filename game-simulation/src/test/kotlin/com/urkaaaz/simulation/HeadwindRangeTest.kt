package com.urkaaaz.simulation

import com.urkaaaz.contracts.EntityId
import com.urkaaaz.contracts.MapDefinition
import com.urkaaaz.contracts.MapWorldDimensions
import com.urkaaaz.contracts.MatchEvent
import com.urkaaaz.contracts.MatchId
import com.urkaaaz.contracts.TerrainProfile
import com.urkaaaz.contracts.TerrainSample
import com.urkaaaz.contracts.Team
import com.urkaaaz.contracts.WindSnapshot
import com.urkaaaz.domain.AmmunitionType
import com.urkaaaz.domain.GameBalanceFixtures
import com.urkaaaz.domain.WorldBounds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HeadwindRangeTest {
    @Test
    fun maximumHeadwindKeepsFortressAmmunitionShortForBothTeams() {
        val ammunitionTypes = listOf(
            AmmunitionType.ROCK,
            AmmunitionType.SIEGE_BOMB,
            AmmunitionType.POWDER_BARREL,
        )

        Team.entries.forEach { team ->
            val opposingFortressId = EntityId(
                "${team.opponent().name.lowercase()}-fortress",
            )
            val moderateHeadwind = if (team == Team.BLUE) -0.5f else 0.5f
            val moderateSiegeBomb = fire(
                team = team,
                ammunition = AmmunitionType.SIEGE_BOMB,
                windAccelerationX = moderateHeadwind,
            )
            assertTrue(
                moderateSiegeBomb.events.any { event ->
                    event is MatchEvent.ProjectileHitEntity &&
                        event.targetId == opposingFortressId
                },
                "$team Siege Bomb should reach in a medium headwind",
            )

            ammunitionTypes.forEach { ammunition ->
                val calmShot = fire(
                    team = team,
                    ammunition = ammunition,
                    windAccelerationX = 0f,
                )
                assertTrue(
                    calmShot.events.any { event ->
                        event is MatchEvent.ProjectileHitEntity &&
                            event.targetId == opposingFortressId
                    },
                    "$team $ammunition should reach the opposing fortress in calm wind",
                )

                listOf(0.75f, GameBalanceFixtures.balance.runtime.wind.maximumStrength)
                    .distinct()
                    .forEach { headwindStrength ->
                        val headwind = if (team == Team.BLUE) {
                            -headwindStrength
                        } else {
                            headwindStrength
                        }
                        val headwindShot = fire(
                            team = team,
                            ammunition = ammunition,
                            windAccelerationX = headwind,
                        )

                        assertTrue(
                            headwindShot.events.any { it is MatchEvent.ProjectileHitTerrain },
                            "$team $ammunition should land short at headwind strength " +
                                "$headwindStrength",
                        )
                        assertFalse(
                            headwindShot.events.any { event ->
                                event is MatchEvent.ProjectileHitEntity &&
                                    event.targetId == opposingFortressId
                            },
                            "$team $ammunition must not reach the opposing fortress at " +
                                "headwind strength $headwindStrength",
                        )
                    }
            }
        }
    }

    @Test
    fun highWindDuringItsFirstTransitionMakesAHeadwindShotLandShort() {
        val opposingFortressId = EntityId("red-fortress")
        val previousScaleShot = fire(
            team = Team.BLUE,
            ammunition = AmmunitionType.SIEGE_BOMB,
            windAccelerationX = 0.25f,
            windAccelerationScale = PREVIOUS_WIND_ACCELERATION_SCALE,
            warmupTicks = WIND_TRANSITION_WARMUP_TICKS,
        )
        val currentScaleShot = fire(
            team = Team.BLUE,
            ammunition = AmmunitionType.SIEGE_BOMB,
            windAccelerationX = 0.25f,
            windAccelerationScale = GameBalanceFixtures.balance.runtime.physics.windAccelerationScale,
            warmupTicks = WIND_TRANSITION_WARMUP_TICKS,
        )

        assertEquals(-1f, previousScaleShot.wind.direction)
        assertTrue(
            previousScaleShot.wind.strength >= HIGH_WIND_THRESHOLD,
            "first transition should reach HUD high-wind strength; got ${previousScaleShot.wind}",
        )
        assertEquals(previousScaleShot.wind, currentScaleShot.wind)
        assertTrue(
            previousScaleShot.events.any { event ->
                event is MatchEvent.ProjectileHitEntity && event.targetId == opposingFortressId
            },
            "The previous wind scale should reproduce the long hit during a high headwind transition",
        )
        assertTrue(
            currentScaleShot.events.any { it is MatchEvent.ProjectileHitTerrain },
            "The current wind scale should resolve the same shot on terrain",
        )
        assertFalse(
            currentScaleShot.events.any { event ->
                event is MatchEvent.ProjectileHitEntity && event.targetId == opposingFortressId
            },
            "A high headwind must keep the shot short while the wind transitions",
        )
    }

    private fun fire(
        team: Team,
        ammunition: AmmunitionType,
        windAccelerationX: Float,
        windAccelerationScale: Float =
            GameBalanceFixtures.balance.runtime.physics.windAccelerationScale,
        warmupTicks: Int = 0,
    ): ShotResult {
        val simulation = DeterministicMatchSimulation(
            matchId = MatchId("headwind-${team.name.lowercase()}-${ammunition.name}"),
            config = SimulationConfig(
                balance = GameBalanceFixtures.balance,
                bounds = WorldBounds(width = WORLD_WIDTH, height = WORLD_HEIGHT),
                windAccelerationX = windAccelerationX,
                windAccelerationScale = windAccelerationScale,
                mapDefinition = flatMap(),
            ),
        )
        val catapultId = EntityId("${team.name.lowercase()}-catapult")
        simulation.start()
        repeat(warmupTicks) {
            simulation.advance(SIMULATION_TICK_MILLISECONDS)
        }
        val windAtLaunch = simulation.snapshot().wind
        simulation.aim(catapultId, directionDegrees = 30f, power = 100f)

        val events = simulation.fire(catapultId, ammunition).toMutableList()
        var ticks = 0
        while (simulation.snapshot().projectiles.isNotEmpty() && ticks++ < MAX_FLIGHT_TICKS) {
            events += simulation.advance(SIMULATION_TICK_MILLISECONDS)
        }
        assertTrue(
            simulation.snapshot().projectiles.isEmpty(),
            "$team $ammunition projectile should resolve within the flight test window",
        )
        return ShotResult(events, windAtLaunch)
    }

    private fun flatMap() = MapDefinition(
        schemaVersion = 1,
        mapId = "headwind-flat-map",
        biome = "green_frontier",
        world = MapWorldDimensions(WORLD_WIDTH.toInt(), WORLD_HEIGHT.toInt()),
        terrain = TerrainProfile(
            sampleStep = TERRAIN_SAMPLE_STEP,
            samples = (0..(WORLD_WIDTH / TERRAIN_SAMPLE_STEP).toInt()).map { index ->
                TerrainSample(index * TERRAIN_SAMPLE_STEP, TERRAIN_HEIGHT)
            },
        ),
        protectedTerrainZones = emptyList(),
        fortresses = emptyList(),
        decorations = emptyList(),
    )

    private fun Team.opponent(): Team =
        if (this == Team.BLUE) Team.RED else Team.BLUE

    private data class ShotResult(
        val events: List<MatchEvent>,
        val wind: WindSnapshot,
    )

    private companion object {
        const val PREVIOUS_WIND_ACCELERATION_SCALE = 390f
        const val HIGH_WIND_THRESHOLD = 0.75f
        const val WIND_TRANSITION_WARMUP_TICKS = 330
        const val WORLD_WIDTH = 7_200f
        const val WORLD_HEIGHT = 4_800f
        const val TERRAIN_HEIGHT = 3_744f
        const val TERRAIN_SAMPLE_STEP = 40f
        const val SIMULATION_TICK_MILLISECONDS = 33L
        const val MAX_FLIGHT_TICKS = 120
    }
}
