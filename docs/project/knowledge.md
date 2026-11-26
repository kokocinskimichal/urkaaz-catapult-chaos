# Urkaaaz project knowledge

## Current state

The project is a modular Android game with a deterministic local match
simulation. The application opens into a roughly 2.5-second `SplashScreen`
using the generated full-screen background, the supplied URKAAAZ! Catapult
Chaos logo, and the exact AFACODE company logo centered beneath it without a
frame or background, then automatically opens the redesigned `DashboardScreen`,
which uses the approved screen reference and its own background asset. The
Android 12+ system splash uses a transparent animated icon to prevent the game
logo from flashing inside the system's rounded icon treatment before this
screen appears. The splash background source is
`assets_src/splash/splash_background.png`, and the game logo source is
`assets_src/splash/urkaaz_game_logo.png`. The 1920x1080 background is copied
byte-for-byte to Android's `drawable-nodpi`; its generation brief is
[`docs/systems/splash-screen-background.agp`](../systems/splash-screen-background.agp).
The Dashboard profile header uses a 40 dp-high universal frame over a lightly
translucent dark fill. Its 72 dp avatar image extends beyond a 64 dp portrait
frame and is centered vertically over the panel; level, lives, gold and
regeneration occupy four equal-width sections.
The Dashboard's Campaign button opens `CampaignScreen`, and selecting a level
opens the loadout screen. A button showing the currently selected language's
flag opens a compact PL/UK/ES selector that changes the Android UI language
and persists it in a separate `language_settings` DataStore; profile reset
does not clear it. Campaign chapter titles are
presentation resources, while Studio displays stable chapter IDs. The PL/ES
translation list has been approved by the user. Fixed-size UI panels were
visually reviewed on the Pixel 8 emulator in EN/PL/ES.
Interactive Android control labels read locale-specific sizes from
`button_typography.xml`. Studio's Typography tab edits 106 control-specific
entries grouped under Common and by screen; a control ID separates repeated
uses of the same string resource. Dashboard `TEST MODE` is EN 14sp, PL 11sp
and ES 9sp. Locale resolution uses the existing `LocalizedContext`.
The dashboard keeps `AD REWARD` visible but inert. Two hidden side anchors are
reserved for future game-event icons; there is no Dashboard event feed yet.
`TEST MODE` opens a chapter-grouped picker for campaign levels 1–54 without
consulting unlock progress. It opens a level-limited Loadout backed by
`DemoLoadoutProgressionPort` (99 per limited stock) and
`InMemoryLoadoutRepository`, then runs the selected campaign scenario with
Debug Tools. It does not write loadout or campaign progress, rewards, or used
stock to DataStore; the result action returns to the level picker.
The loadout core, local player profile and
per-level loadout persistence are implemented with AndroidX DataStore.
Campaign matches start
only after the profile and saved loadout are read, validated and committed.
ShopScreen now supports local OrCoins purchases and post-match stock settlement;
ResultScreen remains a placeholder.
`MainActivity` hides Android status and navigation bars for immersive
full-screen presentation; system bars can be revealed transiently with a swipe.
`CampaignScreen`, `TestLevelPickerScreen`, and `LoadoutScreen` share Android UI chrome values from
`android-app/src/main/java/com/urkaaaz/ui/ScreenChromeMetrics.kt`: a 4 dp edge
inset, 96 × 48 dp Back button, and 6 dp gap before the screen title. Loadout
adds its own 14 dp content inset and 6 dp content top padding inside the shared
outer inset.
Campaign wins are evaluated by RewardSystem and atomically settle gold,
campaign completion, milestone grants and an idempotent receipt in the local
DataStore. The match result popup presents the committed reward and can retry
a failed save without replaying the match.

LifeSystem is implemented in `game-application.application.progression`.
`runtime.campaign.lives` in `game-balance.json` is the canonical source for
initial/max lives and the 900,000 ms regeneration interval; the current balance
revision is `game-balance-20`. New profiles start at 5/5, and non-BLUE_WIN
campaign results consume one life exactly once by `MatchId`. Offline catch-up,
local wall-clock high-water handling, finite capped grants, and additive
time-limited unlimited grants are handled by LifeSystem, not Android UI or
match simulation. `CampaignLevelStartUseCase` revalidates both campaign
progress and LifeSnapshot before entering Loadout and again before starting a
campaign match; Test/Demo bypass the life gate.

LifeState shares the existing `urkaaz_local_progress` Preferences DataStore.
`PlayerProgressionDataStoreCodec` reads profile v1 and writes profile v2 with
life timing, high-water and idempotency receipts; legacy `profile.lives` is
clamped to the configured cap and migrated with a full interval when below
the cap. `DataStoreLifeStateRepository`, reward settlement, stock settlement
and profile mutations preserve one another's fields in atomic updates.
Dashboard reads `DashboardProgressSummaryUseCase`, not the developer preset
summary; Campaign preserves map browsing at zero lives. A failed non-win life
settlement blocks result dismissal and system Back until the same MatchId is
successfully retried. Ad Reward and event sources are not integrated yet.

Terminology convention: **mecz** means the gameplay session and runtime
simulation only. The Android UI is called the **match screen**, while the
selected campaign data is a **campaign level**.

The campaign screen intentionally reuses the legacy visual style only. Its
level count and level selection are driven by the new
`CampaignLevelDefinition` contract. `MatchScenario` carries level availability
and an optional committed `PlayerLoadoutConfig` separately, plus a typed
`AiProfileSelection`. `MatchSession`
limits campaign AI units to the level's `availableUnits`; the player's
committed loadout may narrow that set further for BLUE. AI ammunition choices,
RED ammunition commands, and both teams' limited ammunition inventories are
restricted to the scenario's `availableAmmunition`. Campaign
`availableSpells` are level-wide in the scenario. AI has situational policies
for HASTE, FORTRESS_SHIELD and RUNIC_BASTION, and only emits a cast when the
spell is available, funded and useful. The match ammunition selector is
filtered to level availability and the committed player's equipped slots.

`game-ai` separates catapult/ammunition, recruitment, wave and spell decisions
into registry-selected strategies. `AiProfileCatalog` maps `CADET` to simple
heuristics, `VETERAN` to situational evaluation and `ELITE` to counterplay.
`AiMatchCoordinator` in `game-application` owns the agent lifecycle and
simulation-time reaction cadence; `MatchViewModel` dispatches the resulting
commands through `LocalMatchGateway`. Campaign profile assignment uses CADET
for levels 1–10, VETERAN for 11–30, and ELITE for 31–100. ELITE progression is 0% at
level 31 and 100% at level 100, with bounded interpolation between. AI uses
the match seed and leads moving counterplay targets by movement speed times its
reaction interval. Against a live central objective, it evaluates candidate
ballistic trajectories with the shared `Projectile.advance` step, terrain and
boss hitbox; mobile siege bosses retain their existing target behavior. AI
receives no resource/stat bonuses except the configured RED special-spell
stock. Its spell policies handle each runtime-implemented effect, with at
most one cast per decision. The unused campaign enemy health/fortress
multipliers and separate aim-error/reaction overrides were removed; profile
tuning is the single source for those AI parameters. Base aim errors are
±18°/±30 power for CADET, ±3°/±6 for VETERAN, and ±1.25°/±2.5 for ELITE.
Simple recruitment prefers the least represented affordable unit type;
campaign `availableUnits` still limits the choice. Wave policies use the
explicit `UnitSnapshot.inGarrison` state rather than `moving`, so temporary
garrison repositioning does not prevent dispatch. Simple and situational
profiles wait for the configured normal wave group (currently three units);
counterplay can dispatch a smaller group when the fortress is threatened or
enemies approach. Levels 1–4 only allow DEFENDER, and CADET's configured
recruitment interval remains eight seconds.
The match unit panel hides unit icons not available to the campaign level or
committed player loadout; insufficient supply still disables available units.

The implementation rationale and acceptance criteria for boss targeting and
spell use are documented in
[`docs/systems/ai-boss-spell-improvement-plan.md`](../systems/ai-boss-spell-improvement-plan.md)
and its implementation prompt. An integration test verifies a RED
`BossDamaged` event for a central boss. `MatchSession` and the simulation own
spell validation and stock consumption; RED stock comes from
`runtime.aiStrategy.specialSpellStockPerMatch` for each available special
spell, while BLUE stock remains profile inventory.

`game-application/application/loadout` owns the canonical immutable
`MatchLoadout`, deterministic defaults, stored-selection normalization,
typed validation, asynchronous progression/repository ports, and the
read-only `LoadoutCatalog` presentation projection of domain balance data.
`PlayerProgressionUseCases` initializes a new profile from the confirmed
legacy baseline (`FORTRESS_SHIELD`, zero gold and zero limited stock).
AndroidX DataStore adapters persist that profile and committed per-level
loadouts separately. `LoadoutScreen` edits units, ammunition slots and spells,
shows item details in an in-screen page, preserves the draft/scroll when
returning, and only navigates after a successful commit. Its three horizontal
carousels use equal-sized cards and list available/selected options first;
five dedicated full-card unit illustrations are mapped by
`LoadoutAssetCatalog`. Unit, ammunition and spell cards share a full-card
illustration layout and a centered Cinzel SemiBold title over a slightly
translucent dark bottom strip, with compact status or item metadata beneath.
Loadout keeps its distinct two-panel `loadout_header_frame.png`, with title
and live campaign level on separate lines. Dashboard, Shop, and future screens
use `shared_header_frame_low_profile.png`, a separate single-panel title
frame. Its source and Android drawable copies must remain byte-identical.
The three Loadout category panels wrap to their headers and carousel cards
instead of stretching vertically; their horizontal margins and gaps are equal.
Selection frames, check badges and information buttons use supplied
transparent PNG assets (`loadout_card_selected_frame`,
`loadout_card_selected_badge`, `loadout_card_info`) rather than
native-drawn shapes or text glyphs. Original files are kept in
`assets_src/loadout/ui/`; Android resources use `drawable-nodpi`.
Cinzel SemiBold is the global Android game UI font and is also explicitly
applied to text rendered on custom canvases.
Live-text button controls explicitly use the shared `UiTypography` helper to
retain Cinzel SemiBold. Button labels baked into image assets are unchanged.
Level-unavailable units, ammunition and spells, plus locked spells, are
desaturated and dimmed with the supplied centered lock asset; the card hides
the visible availability/locked label while retaining accessible descriptions.
The "AVAILABLE", "FIXED" and "UNLIMITED" text labels are hidden on cards;
limited-stock amounts remain visible. Unlimited ammunition uses the supplied
infinity icon from `assets_src/loadout/ui/loadout_unlimited_icon.png`, mapped
to `R.drawable.loadout_unlimited_icon`. Fixed ROCK also shows its supplied
gold lock marker next to the infinity icon. Five approved full-card ammunition
illustrations are stored in `assets_src/loadout/ammunition-cards/` and mapped
to their `loadout_ammunition_*_card` drawables for carousel rendering.
The bottom Loadout summary displays separate live unit, ammunition and spell
counts beside the supplied category icons in `assets_src/loadout/ui/`; labels,
counts, status and the Start Match button remain Android-rendered text and
controls. The Start Match button uses separate transparent normal and pressed
backgrounds from `assets_src/loadout/ui/`; its live label is dark and bold.
The XS family uses a 32dp graphic inside a 48dp touch target: Short for Loadout
`BACK`, Normal for campaign `NEXT LEVEL`, and Long for match restart actions.
Each selector swaps its matching normal/pressed PNG. The larger Start Match
button retains its original 220 x 54 dp selector and layout.
The reusable red button backgrounds are stored in `assets_src/loadout/ui/`
and Android `drawable-nodpi`, with normal/pressed selectors for XS, S, M, L,
XL, XS short, and XS long. Their fourteen PNGs are imported for future UI use;
current screens do not yet select this red family. Labels remain live Android
text and should use a light, high-contrast color on red.
The dark button backgrounds are also stored in `assets_src/loadout/ui/` and
Android `drawable-nodpi`, with normal/pressed selectors for the same seven
footprints. They use a charcoal face with bronze/gold trim and are not yet
assigned to a screen; labels remain live Android text in a contrasting light
color.
The shared match-result popup panel is stored at
`assets_src/match/result-ui/match_result_popup_panel.png` and
`drawable-nodpi/match_result_popup_panel.png`. It has a transparent
illustration window and is used by the in-match Victory/Defeat popup; the
approved 1499 x 1049 preview was upscaled to the AGP's 2400 x 1680 canvas.
The outcome plaques are stored at
`assets_src/match/result-ui/match_result_{victory,defeat}_plaque.png` and
Android `drawable-nodpi`; the popup layers the matching plaque under its live
outcome title. The source PNGs are 1920 x 480 RGBA canvases.
Eleven approved full-card spell illustrations are stored in
`assets_src/loadout/spell-cards/` and mapped to their
`loadout_spell_*_card` drawables for carousel and detail rendering. The
11-type generation prompt is `docs/systems/loadout-spell-card-art.agp`.
`CampaignSystem`
persists completed levels, the highest unlocked level and applied milestone
IDs separately from the profile. Only `BLUE_WIN` advances the campaign. The
campaign selector marks completed levels and disables them, while the
application also rejects their selection. The match result remains an overlay
over the dimmed battlefield. `NEXT LEVEL`
appears only after that completion is persisted and opens the next level's
Loadout; during a pending save, NEXT LEVEL stays disabled while campaign return
remains available. The controller dispatches the enabled action directly;
completion and level eligibility are owned by the popup state mapper rather
than rechecked against potentially stale render state. Failed saves offer retry
plus campaign return. Defeat offers retry and campaign return, while demo
matches offer retry and Dashboard return.
The popup uses live level/biome and outcome text with the shared panel,
outcome-specific plaque, and existing button assets. Separate Green Frontier
Victory and Defeat illustrations are stored in `assets_src/match/result-ui/`
and Android `drawable-nodpi`, sized to the panel window. The popup shows the
committed reward breakdown and total; hit-based bonuses also use transient
world-space feedback during the match.
Haste is awarded for level 5 and Heal for level 7; their availability starts
at levels 6 and 8. Campaign rewards are projected into Loadout progression,
and preferred spells affect only newly generated defaults. TutorialSystem v1
is implemented in `game-application.application.tutorial`, with the Android
`TutorialHost`, versioned DataStore progress and Studio Tutorials editor. The
bundled catalog contains only localized `match.basics`; other screen/mechanic
tutorial content awaits user approval. `TutorialHintView` uses the shared
`match_hud_universal_frame` and existing dark/gold button assets at a maximum
width of 280 dp. `TutorialHintPlacer` centers AUTO hints in the wider available
side region with a 24 dp target gap, falling back above/below only when neither
side can fit the hint. Accepted ammunition selection, unit deployment, wave
send, fire and spell actions reach tutorial completion counters. Studio filters
step targets by the trigger/scope screen, and the server rejects incompatible
target screens. The SpellSystem has implemented
runtime effects for `FORTRESS_SHIELD`, HASTE and `RUNIC_BASTION`; AI uses these
three effects situationally, while the other eight spell effects remain
unimplemented. HASTE costs 50
mana and catalogues at 900 gold, lasts 15 seconds (an approved change from the legacy 5-second
baseline), doubles movement speed for deployed allies only, includes units
deployed while active, refreshes on recast without stacking, and
multiplicatively combines with SLOWED; STUNNED still stops movement. Its timer
and per-unit HASTED status are exposed in snapshots. Its 15-second countdown
uses the same top-down icon shade as depleted Fortress Shield HP, with the
remaining seconds retained in the accessibility description. The user-approved
12-frame gold/turquoise orbiting-chevron effect is integrated as
`anim_spell_haste_orbiting_chevron_000.png`–`anim_spell_haste_orbiting_chevron_011.png`; it loops
behind living, moving HASTED units, distributing the frames across 16 match
render ticks (about 22.7 fps at the current 33 ms tick), and mirrors with
facing direction. All frames are unique RGBA 1024×576 PNGs with transparent
edges and at least 69 px of visible-content margin. The prior wind-trail and
quickstep generations remain archived under `assets_src/spells/haste/`; the
current source image and AnimGen ZIP/video are under
`assets_src/spells/haste/orbiting-chevrons-first-frame.png` and
`assets_src/spells/haste/orbiting-chevrons/`. Its copy-ready brief is
[`haste-orbiting-chevrons-first-frame.agp`](../systems/haste-orbiting-chevrons-first-frame.agp).
Runic Bastion uses shared `288 × 216` world-space geometry, is lifted 12 world
units above its terrain foundation, and has 360 HP. Its center is offset 436
world units toward the battlefield center from the team's gate attack point.
Its approved creation sequence is 20 RGBA 640×360 frames,
`anim_spell_runic_bastion_creation_000.png`–`anim_spell_runic_bastion_creation_019.png`, loaded strictly
by `BattlefieldAssetCatalog.runicBastionCreationFrames`. It plays once at 120 ms
per frame (2.4 s total) when a new Bastion appears, freezes while paused, then
holds the final frame. `RunicBastionPresentation` maps the visible artwork
bounds to the shared geometry, with the terrain cap rendered over its lower
edge. The approved trimmed ZIP and original 24-frame creation generation,
together with the shared source/reference images, are preserved in
`assets_src/spells/runic-bastion/creation/`; the untrimmed generation's clipped
flash frame is not imported. After creation, an approved
24-frame RGBA
640×360 idle loop (`anim_spell_runic_bastion_idle_000.png`–`anim_spell_runic_bastion_idle_023.png`)
plays at 167 ms per frame; the central rune has a small user-approved
shape/size variation during its glow pulse. Its source ZIP/video and review
previews are in `assets_src/spells/runic-bastion/idle-runes/`. The approved 24-frame destruction
revision uses an expanded transparent input canvas (`source_scale = 0.5`); all
RGBA 640×360 frames stay inside the canvas without touching its edges. It plays
once at 167 ms per frame after the Bastion disappears. Since the wall occupies
a smaller area of that source canvas, the renderer maps the destruction
sequence's first-frame visible bounds separately so the wall retains the same
world-space size and ground anchor as creation and idle. The new and previous
source ZIPs, videos, and review previews are preserved in
`assets_src/spells/runic-bastion/destruction/`. Attacking units hold their
positions until the destruction animation ends; other advancing enemies cannot
cross the Bastion footprint during that interval. The 4,008 ms duration is
shared between simulation and presentation by `RunicBastionAnimationTiming`.
The HUD keeps the Runic Bastion spell icon dimmed while the player's Bastion
exists and restores its normal availability styling after destruction.
The shield costs 80 mana, has 150 HP, and
intercepts projectiles within the same fortress-centered ellipse used by its
world-space rendering. Its hit animation starts at frame 04 and remains
visible when the hit depletes the shield. `FortressShieldGeometry` in
`game-contracts` is the shared shape definition. Mana starts at 100,
regenerates 1 every 0.8 seconds of simulation time, and is exposed through
match snapshots. Spell-card artwork is available, but artwork for the
remaining world effects still needs to be mapped as those effects are
implemented.

Future idea, not implemented: progression could grant an otherwise limited
ammunition type a temporary effective unlimited entitlement after a qualifying
user action (15 minutes is an example, not approved balance). Keep the base
ammunition catalog immutable; model the grant and expiry in progression, then
project it into Loadout validation and match inventory rules. Expiry during an
active match, clock authority and grant stacking remain undecided. Details are
recorded in `docs/systems/loadout-system.md` and
`docs/systems/ammunition-design.md`.

Combat randomness uses `SimulationConfig.combatRandomSeed`, generated by
`MatchSession` on every start and restart and published through
`MatchEvent.MatchStarted`. `MatchReplay` in `game-application` captures that
seed, initial match configuration, accepted commands, pause/resume/stop
transitions and simulation time-step commands; `MatchReplayPlayer` reproduces
the trace in-process. Replay records are not persisted to disk and have no UI.
Each unit receives one seeded first-attack delay from zero to half its own
cooldown; later attacks keep the existing cooldown. Unit and ammunition damage
rolls are clamped to 80%-120% of base damage. Each lingering ammunition effect
reuses the same impact roll for all ticks. The simulation's damage-roll helper
accepts a team luck bias for future effects, but no LUCK spell or modifier
runtime is implemented.

Campaign progress is initialized at level 1 in the versioned local campaign
DataStore namespace. `CampaignScreen` reloads progress asynchronously and
blocks selection on storage/corruption failures; it no longer exposes all 100
levels by default. Campaign fortresses use 500 HP each unless the sparse
`runtime.campaign.fortressHealthOverrides` balance entry sets BLUE and/or RED
independently for that global level. `MatchScenario` carries the optional team
overrides, `MatchSession` resolves them before the standard HP and records the
effective values in replay configuration. Studio Balance → Runtime → Campaign
shows all levels grouped by the canonical chapter catalog, indicates inherited
values and can reset each side to the standard. Demo mode preserves its
existing 5000 HP BLUE fortress and 500 HP RED fortress. The checked-in balance
currently overrides level 1 to 200 HP for each team.

`game-campaign/src/main/resources/campaign-chapters.json` is the canonical
ten-chapter catalog read by `CampaignChapterRegistry` and Studio. It defines
ordered chapter IDs/ranges, biome assignments, and boss positions 5 and 10.
`CampaignLevelDefinition` derives its map biome from this registry without
changing map geometry or gameplay balance. In `android-app`,
`CampaignChapterProgressMapper` projects persisted campaign progress into
completed/current/preview chapter pages and completed/available/locked level
markers. The available level is selected by default; tapping it changes
screen-local selection, and **Start Level** calls the existing
`CampaignSystem.selectLevel` before opening Loadout.

`CampaignScreen` is a full-screen map carousel with a compact 52dp-high live
HUD header, side navigation arrows, horizontal swipes, fortress/boss markers,
state-specific level plaques, completed/locked badges, and a shared
available-level glow.
The visible chapter set remains all completed chapters, the current chapter,
and at most one locked preview. Chapter navigation is screen-local and does
not add routes to `AppNavigator`; the page indicator uses the chapter's
position in the full ten-chapter registry. The map and its markers use the
same center-crop transform as the shared
`game-campaign/src/main/resources/campaign-map-layouts/<chapterId>.json`
anchors.
`CampaignMapPresentationCatalog` resolves authored map assets for Chapters
1–3. When a chapter 4–10 layout is absent, Android uses the Green Frontier
background and anchor coordinates as a presentation-only fallback, remapping
anchor level IDs to that chapter's global range. Marker kinds and progress
remain sourced from the chapter registry and `CampaignChapterProgressMapper`.
`CampaignMapLayoutRepository` remains strict, and Studio continues to report
the missing authored layouts; invalid data and storage failures do not use
the fallback.
Chapter 1's current `campaign_chapter_01_green_frontier_map` image is
1672x941, with ten empty fortress sites on one continuous route and highlighted
boss sites at levels 5 and 10. Its source/runtime copies match. The normalized
marker anchors remain in the shared layout; the user can continue repositioning
fortresses and boss markers in Studio.
Chapter 2 now uses the supplied `campaign_chapter_02_broken_valley_map` image
(1717x916), with ten site anchors for global levels 11–20 in
`campaign-map-layouts/broken_valley.json`; the source and Android drawable
copies are byte-identical. Its display title is Frostbound Vale (Mroźna Dolina
in Polish and Valle Escarchado in Spanish); stable chapter ID and map asset keys
remain `broken_valley`.
Chapter 3 is Ironwood/Copperwood and uses the supplied
`campaign_chapter_03_ironwood_map` image (1672x941), with ten site anchors for
global levels 21–30 in `campaign-map-layouts/ironwood.json`; boss sites remain
levels 25 and 30. Chapter 4 is Ashen March/Ashen March and reuses the original
`campaign_chapter_04_ashen_march_map` image (1672x941), with its original
normalized positions remapped to global levels 31–40 in
`campaign-map-layouts/ashen_march.json`; boss sites remain levels 35 and 40.
Chapter 5 is Whispering Marsh/Sunken Marshes and has no authored campaign map
yet. Demo now uses the Sunken Marshes biome with the dedicated
`background_sunken_marshes.png` battlefield background; its authored `demo-map`
geometry and shared Green Frontier decoration aliases remain unchanged.
Source and Android drawable copies for Chapters 3 and 4 are byte-identical.
Transparent 256x256 left/right navigation arrows are stored in
`assets_src/campaign/ui/campaign_map_nav_arrow_{left,right}.png` and mirrored
byte-for-byte in Android `drawable-nodpi`; CampaignScreen uses them with
localized accessibility labels and touch targets of at least 48 dp.
Boss markers resolve a level's encounter profile through
`CampaignLevelDefinition.bossProfileIdForLevel` and the balance profile's
`presentationKey`. `CampaignMapView` uses the matching boss sprite and optional
campaign-marker idle while preserving the existing plaque, status, selection,
and accessibility behavior; landmarks without a boss profile retain the
generic boss marker. Boss landmark art now renders at 72 dp, 150% of its former
48 dp size; fortress art and live level/status overlays are unchanged.
The previous chapter thumbnail strip, its selected/other frames, and the
shared parchment selector asset have been removed from runtime resources.
Their source sprite sheets and original square emblems remain in
`assets_src/campaign/` as historical/regeneration references; they are not
loaded by CampaignScreen. The full-screen carousel uses no chapter thumbnail
assets or outer campaign frame. `campaign_map_frame_overlay.png` remains
available to Test Mode and Studio's Campaign preview.

The Studio Campaign tab edits the same chapter and layout JSON through
`/api/campaign/*`; it never modifies `MapDefinition` or Android resource IDs.
It supports all ten marker positions (fortresses and bosses), drag and numeric
normalized X/Y input, and per-chapter Save/Discard/Cancel handling. Only
Chapters 1–4 currently have map art; missing-art chapters show a message and
disable editing. A saved layout is used by the game after the next build or
application restart. X/Y validation is independent per axis, and the server
holds a filesystem lock across the expected-hash check and atomic replacement
so separate Studio instances cannot overwrite one another's concurrent save.
Source art and copy-ready prompts live under `assets_src/campaign/` and
`docs/systems/campaign-map-*.agp`.

The Dashboard's confirmed **RESET** action uses
`PlayerProgressResetRepository` to clear the shared local Preferences DataStore
in one update. This resets campaign progress, profile gold/unlocks/stocks,
saved loadouts, and reward receipts; storage failures remain explicit and do
not produce a success message. The screen uses the approved background at
`android-app/src/main/res/drawable-nodpi/dashboard_background_approved.png`;
the unused legacy Dashboard background and button/logo drawables were removed.
Its source and accepted screen reference are under `assets_src/dashboard/`.
The title uses the shared low-profile `shared_header_frame_low_profile.png`;
the profile uses `match_hud_universal_frame.9.png` over a lightly translucent
rounded dark fill. The avatar uses
`dashboard_hud_portrait_frame.png`.

Campaign maps use one immutable JSON contract in `game-contracts`:
`MapDefinition` contains a map ID and biome, fixed world dimensions,
`terrain.heightSamples`, protected zones, fortresses, visual-only decorations,
an initial camera anchor and zoom, and generation metadata. Catapults, terrain
tiles, editor state and gameplay objects are excluded. `MapDefinitionRepository`
strictly decodes bundled JSON and reports explicit load failures;
`MapDefinitionValidator` checks schema, fixed world dimensions, known biome and
assets, terrain, protected zones, fortress placements, decoration bounds and
transforms, relic soil footprints, and camera framing. Ordinary decorations
may be placed at any height within the map and on slopes.

The normalized `game-campaign/src/main/resources/maps/demo-map.json` came from
the supplied `~/Downloads/web-map.json`; the source file was not modified.
Android also bundles the same file at
`android-app/src/main/assets/maps/demo-map.json` for offline loading.
`CampaignLevelDefinition` looks for `chapter<ordinal>-level<globalLevel>` and
uses the bundled map when it exists; missing level maps still use the
intentional `demo-map` transition fallback. Chapter 1 Levels 1–10 now have map
JSON files in both resource locations; other levels without a
dedicated JSON currently use `demo-map`. The Studio Maps save dialog selects
the campaign chapter and global level, derives this stable map ID, and saves
through the paired-map hash guard into both resource locations. Level 4
is a seeded Studio-authored map; its current terrain, foundations and
decorations are recorded in the paired JSON files and `generationMetadata`.
This is a transition mapping, not yet a complete one-map-per-level campaign.
The former Kotlin campaign map
definitions and map authoring builder have been removed.
Chapter II uses a level-specific battlefield map whenever
`chapter<chapterNumber>-level<globalLevel>.json` exists. Level 11 has the
authored `chapter2-level11.json` Frostbound map in both the campaign resource
and Android asset locations; levels 12–20 still fall back to `demo-map`
geometry with the chapter's Frostbound biome. These maps add no gameplay
modifiers.

Catapult positions are derived from fortress positions by
`CatapultPresentationContract`, and simulation dimensions always come from
`WorldDimensions`. The map's biome is the rendering-theme source. Decorations
use stable asset keys and remain visual-only; buried Relics use
`relic.<biome>.small.<index>` or shared `relic.shared.medium.<name>` keys and
validate their size-specific soil footprint. The shared medium set is
available to every biome.

The web and Kotlin editor codecs read and write the same strict schema-1 JSON.
Selection, cap visibility and generator presets remain editor-only; production
JSON contains no editor phase, catapult placements, terrain tile placements
or generic object list. The web editor derives its preview catapults from
fortress placements, syncs the shared terrain asset index for decoration-key
validation, and keeps those editor-only catapults out of exported JSON. The
Android camera consumes authored framing data without changing simulation
state. Both campaign and editor maps are available offline.

The Sunken Marshes background is `background_sunken_marshes.png`, an opaque
1536×1024 RGB dawn panorama stored in
`assets_src/user_reference/background_sunken_marshes.png` and mirrored byte for
byte at Android `drawable-nodpi/background_sunken_marshes.png`. Its brighter
turquoise/emerald palette and warm misty-morning light are presentation-only.
The current image uses a more distant, slightly elevated panorama of the same
marsh basin, with smaller foreground elements and broader visible water and
islands.
Frostbound's active repeating soil tile is
`terrain_frostbound_soil_00.png` (1024×1024 RGBA), mirrored for Android as
`terrain_frost_soil_fill_00.png`. The separately archived variant `01` is
available for comparison but is not selected by the renderer.
The shared terrain catalog now indexes the complete legacy decoration sets:
Green Frontier (6 trees, 6 rocks, 6 props), Frostbound (6, 6, 12), Copperwood
(8, 6, 6), and Ashen March (6, 6, 8). Sunken Marshes intentionally shares the
Green Frontier grounded assets; that alias is recognized by both the editor
and `AssetCatalog`, so its palette choices also pass campaign map validation.
The editor can change either foundation height at any time. The associated
fortress and catapult move together, the protected samples remain flat at the
new height, and adjacent samples use the same smooth falloff as a manually
moved terrain control point. Random Map rerolls a seeded draft with independent
terrain and decoration-density presets; ordinary decorations keep manually
editable world-space Y independent from later terrain edits, while Relics
remain fixed and protected by soil validation.
The editor can also raise or lower the complete map scene relative to its
fixed background. Terrain, fortresses, derived catapults, protected zones,
decorations and Relics move together in one undoable operation; world bounds
prevent moving authored coordinates or Relic footprints out of the map.
Selected map decorations and Relics display corner handles: radial dragging
scales around the visual center while angular dragging rotates; the selected
object panel remains available for precise numeric transforms.

Animation frame PNGs use the shared convention
`anim_<category>_<target>_<type>[_<variant>]_<frame:3>.png`, with categories
`character`, `spell` and `ammunition`. Names are lowercase snake_case, team
variants are `blue`/`red`, and neutral sequences omit the variant. Every
sequence starts at `000`, uses three-digit indices and has no gaps. Character
locomotion aliases (`jog`, `run`, and generic `anim`) normalize to `move`;
`fight` normalizes to `attack`, and `death_anim` to `death`. Examples:
`anim_character_defender_move_blue_000.png`,
`anim_spell_runic_bastion_creation_000.png`, and
`anim_ammunition_fire_rain_fragment_flight_000.png`. Android's battlefield
asset loader and animation-asset tests use this naming. The 1,178 imported
frames currently form 19 character, 6 spell and 14 ammunition sequences.
Demolisher has no red death sequence; the existing Fire Rain `impact` sequence
is retained as an asset but is not currently loaded by the runtime catalog.
Projectile catalog entries that use the shared animation helper provide the
`anim_ammunition_<target>` prefix; the helper appends `_flight` and `_impact`
to resolve the matching frame sequences.

Every generated animation prompt—character, spell, or ammunition—must
explicitly require the complete subject and every effect to remain inside the
canvas on every frame, with transparent safety margins on all sides. Prompts
must forbid cropping and any content touching or crossing a canvas edge, and
direct the model to reduce subject/effect scale or expand the canvas when
needed. Treat this as a generation requirement, not just a post-export check.

The current match HUD uses a three-zone top rail (BLUE fortress health,
Retreat/timer/wind/pause, RED fortress health) and a three-group bottom dock
(Supply and units/orders, ammunition, spells and Mana). The Supply/Units group
is wider than the Spells/Mana group to fit its resource gauge and deployment
action; ammunition remains centered between them. Dock headings are aligned to
their subareas: Supply/Units, Ammunition, and Spells/Mana. Each loadout group
displays at most three real choices. Unit and ammunition choices
follow the committed loadout and level availability; spell choices follow
those filters, use a shared `MatchUiAction.CastSpell(spellType)` path, and
remain disabled when their canonical catalog definition has no implemented
effect. Spell costs, unit Supply costs and mana capacity come from
`LoadoutCatalog`; the simulation and HUD share
`SupplyConfiguration.MAXIMUM_SUPPLY`.
The Supply gauge uses the approved 256 x 256 crate icon from
`assets_src/match/hud/match_hud_supply_icon.png`, mirrored in the Android
`drawable-nodpi` resources. Its live current/maximum counter is centered over
the icon like the Mana value on a subtly darkened translucent backing. The
Supply progress ring is retained around it and animates smoothly between
values; the complete Supply gauge is 80 x 80 dp, matching the Mana orb.
Mana is rendered as a dynamic deep-blue liquid fill (`#18598E`) with a
transparent gold-filigree shell supplied by the user, normalized to 512 x 512
and layered above it. The orb occupies an 80 x 80 dp view, with its
current/maximum value centered over the glass and a subtle shadow for
contrast. The short presentation-only ripple remains native UI; the shell
replaces the programmatic rim and highlight.
The BLUE and RED fortress-health cards share the reusable `HealthCardView`,
which receives the team label and health-bar color as parameters. The current
match HUD uses `HudPanelStyle.universalFrameBackground()` for the complete
dock, both health cards, and the timer module. The dock groups no
longer have individual frames; subtle dividers are drawn by Android between
groups and between timer/wind and pause. The approved source is
`assets_src/match/hud/match_hud_universal_frame.png`, with the Android
Nine-patch at `android-app/src/main/res/drawable-nodpi/match_hud_universal_frame.9.png`.
Major HUD panels use a subtle, rounded Android elevation shadow rendered in
code; shadows are not baked into panel assets. Spell feedback is shown as text
only above the dock after an actual cast attempt, then fades after 2.5 seconds.
No persistent `READY` panel or reserved strip space is used.
Retreat opens a confirmation dialog, pausing a running match until the player
chooses. Cancelling resumes only a match paused by the dialog; confirming sends
`MatchCommand.Surrender`, records `MatchOutcome.SURRENDER`, and opens the
standard defeat result without campaign completion. The Retreat button uses a
transparent 256 × 256 PNG at
`assets_src/match/hud/match_hud_retreat_runner.png`, integrated as
`android-app/src/main/res/drawable-nodpi/match_hud_retreat_runner.png`.
The ammunition selector shows only each ammunition name below its icon, with
finite stock as a small numeric badge and unlimited stock as an infinity-icon
badge. Reload countdowns are drawn over the icon; a dark overlay recedes across
the icon and selected orange background with reload progress, and the icon is
disabled until it is ready. Changing the selected ammunition starts that type's
full catalog-defined reload; selecting the same type again does not reset its
timer. AI waits for a newly selected type's reload before issuing its shot.
Unit selector names appear beneath icons, with Supply costs in small badges on
the icons. Unit, spell, and ammunition artwork is rendered at up to
50 x 50 dp inside 60 x 60 dp slots. The Send Wave button is 66 x 66 dp, 10%
larger than the neighboring 60 x 60 dp icon slots. Unit, spell, and ammunition
stock/cost badges are 20 x 20 dp; the ammunition reload countdown badge is
20 dp high.
The Mana orb's liquid and Supply crate artwork are each approximately
50 x 50 dp inside their 80 x 80 dp views. Send Wave uses its square normal and
pressed button artwork without a visible text label. The two button states are
stored under `assets_src/match/hud/`, imported to Android
`drawable-nodpi/`, and selected by
`match_hud_send_wave_button_states.xml`.
Spell-card artwork is center-cropped to fill each framed 60 dp slot without
side letterboxing, keeping the central illustration prominent. Each slot shows
only the spell name beneath its icon and the Mana cost in an overlaid badge;
persistent READY, ACTIVE, PLANNED, and LOW MANA labels are omitted.
Availability and active state remain conveyed through the slot's visual state
and accessibility description.
The wind indicator is 28 dp and selects a directional icon variant for low,
medium, or high strength; the textual strength label is reserved for its
accessibility description.

The current match HUD also displays:

- match countdown timer, wind direction/strength, and Retreat/pause controls;
- BLUE and RED fortress health in the top rail, while world reload indicators
  remain beside their catapults;
- Supply, committed unit choices with canonical costs, and `SEND WAVE`;
- up to three committed ammunition choices with stock/reload information;
- up to three committed spell choices, Mana and shared spell status feedback;
- the existing result overlay and restart action; match navigation is available
  through the result flow rather than a separate top-rail Back button;
- a `RESTART MATCH` control after the match outcome overlay, which restarts the
  current local match through `LocalMatchGateway.restart`;
- transient spell feedback that does not reserve space or move the dock.
- `MatchViewModel` blocks firing when the selected limited ammunition has no
  remaining stock, preventing an exhausted selection from crashing the Android
  match screen.
- The demo match's Debug tools can enable a world-coordinate readout beside a
  mouse cursor. `BattlefieldView` handles hover, generic-motion and pointer-move
  events, and `BattlefieldCameraController.screenToGameWorld` converts them
  through the current camera transform and viewport dimensions; campaign debug
  tools omit this demo-only option. Demo debug startup keeps automated RED unit
  recruitment and waves enabled by default; a Debug Tools checkbox can disable
  that automation for manual enemy-unit testing.
- The demo starts with light eastward wind (`direction = 1`, `strength = 0.25`),
  enabling the deterministic wind system: it begins transitioning after eight
  seconds and selects another wind target every 18–24 seconds.
- The match tick reads the immutable simulation snapshot through
  `LocalMatchGateway` before advancing. An advance that itself transitions to
  `FINISHED` must return its final snapshot and events without checking
  `requireRunning()` again; this lets the match screen render the result popup
  without a spurious terminal-tick exception. If a tick later observes an
  already-finished snapshot, `MatchViewModel` also drains pending events so
  `MatchFinished` still reaches campaign completion.
- legacy-style unit deployment controls above the ammunition selector;
  selecting a unit sends `MatchUiAction.DeployUnit`, spends team gold and
  exposes the deployed unit through the match snapshot.
- Unit visuals were migrated from the legacy resource set into
  `android-app/src/main/res/drawable-nodpi`: icons for the deployment panel,
  left/right unit sprites, and the available legacy animation frames. The
  battlefield uses the matching left/right sprite for each deployed unit.
- Unit battlefield placement follows the legacy renderer contract: the
  sprite's bottom is anchored to the ground baseline, dimensions are derived
  from the legacy type heights (`144/150/170/220` world units), the shared
  `0.96` sprite scale is applied, and the raging boar keeps its `1.6` visual
  multiplier. The shared `WorldScale.UNIT_SCALE` is now `3.0` for all unit
  presentation sizes; simulation separation and collision rules remain stable.
  Deployed units use the simulation ground line rather than the previous
  floating `0.72` height.
- A sent wave marks its units as moving, advances them toward the opposing
  fortress during simulation ticks, and switches rendering to the copied
  legacy movement animation frames.
- Supply starts at 20 for each team and regenerates by one point every three
  seconds up to a regeneration cap of 20. Wave deployment starts from the
  unit's garrison position without an artificial positional jump, and movement
  uses the legacy `0.45` speed scale multiplied by the global `2.0` movement
  rule.
- Unit waves resolve legacy-style interactions in the deterministic simulation:
  Defenders and Raging Boars fight nearby enemy units, Slingmasters attack
  visible-range targets, Demolishers detonate on unit contact, and Sappers
  bomb the nearest hostile boss, active Runic Bastion, or enemy fortress along
  their route before returning toward their own fortress. Units attack the
  enemy fortress when no enemy unit is in contact, and damage is emitted
  through the existing match events.
  Slingmasters have a configured 460-world-unit attack range. Target
  acquisition honors at least that range; once a target is in range, the unit
  holds its current position instead of retreating to maintain exact maximum
  range. If a target is behind and out of range, it resumes forward movement.
- Shared-target combat synergy counts living Defenders, Raging Boars and
  Slingmasters that can attack the same unit or boss. A Slingmaster contributes
  while its target is in ranged attack range, and its own ranged hits receive
  the multiplier. Each participant after the first adds `0.15x`, capped at
  `2.00x` from eight participants; Sappers and Demolishers do not participate.
- At a fortress or Runic Bastion front face, a Demolisher enters `THROWING`,
  moves 90 world units forward over 0.5 seconds, then detonates at the endpoint.
  Unit contact still detonates immediately. Fortress blast falloff uses
  distance to the hitbox surface rather than its center.
- Unit behavior is implemented by dedicated `DefenderUnit`, `SapperUnit`,
  `DemolisherUnit`, `RagingBoarUnit`, and `SlingmasterUnit` classes. Their
  balance values live in `game-balance.json`; `UnitCatalog` supplies typed
  configurations to `UnitFactory`, which creates the dedicated class without
  embedding stat values in unit behavior.
- Melee units stop `150` world units from their target and attack from that
   standoff distance, with `55` additional world units per formation rank. This
   keeps opposing sprites visually separated while preserving melee attacks.
- Newly recruited units occupy the fortress-side garrison slot while older
  units walk outward into the next slot instead of overlapping. The first slot
  is `690` world units from the world edge on full-size maps (`worldWidth - 690`
  for RED), with `70` world-unit spacing. Maps narrower than `2000` world units
  clamp that first-slot distance to leave `60` units to the midpoint.
  Garrison repositioning uses a slower `0.22`
  movement scale, also multiplied by the global `2.0` movement rule; walk
  animation frames advance at half the previous cadence. Unit
sprites use a `0.308` presentation multiplier after the additional 20% size
reduction.
- A newly recruited unit spawns behind the existing garrison line and walks
toward the first production slot instead of appearing at its final position.
Its rear spawn distance is a fixed `20` world units, independent of the
number of units already in the garrison.
- Idle animation frames are used where legacy assets provide them
(`DEFENDER` and `RAGING_BOAR`). Each unit applies a stable entity-ID-based
frame offset so idle and walking animations do not start in sync. The shared
animation clock uses a long cycle so idle sets with more than 16 frames are
not truncated to a subset; unit frame playback advances at approximately
`7.5 FPS` to match the slower legacy feel.
- Shared BLUE/RED team-texture masks desaturate the fabric texture by 20%
  toward its original luminance before applying frame lighting. Android
  rendering and the Studio animation preview use the same transform for
  every masked character, including Defender, Demolisher, Raging Boar, Sapper,
  and Slingmaster.
- Slingmaster idle, movement, attack and death use shared transparent 256x256
  sequences: `anim_character_slingmaster_idle_NNN` (60 frames),
  `anim_character_slingmaster_move_NNN` (16 frames),
  `anim_character_slingmaster_attack_NNN` (27 frames), and
  `anim_character_slingmaster_death_NNN` (30 frames). Each sequence has
  per-frame garment masks under
  `android-app/src/main/assets/animations/slingmaster/masks/`; BLUE and RED use
  the existing fabric textures, and RED mirrors the shared frames and masks.
  Idle and movement use a `2.18x` canvas scale and `0.0677` bottom-padding
  ratio; attack uses `2.88x` with `14/256` padding, and death uses `2.88x`
  with `0.0533` padding. Attack also applies a team-direction horizontal offset
  to align its framing with idle and movement. `UnitDeathAnimationRetention`
  holds a defeated Slingmaster until the non-looping death sequence finishes.
  Original idle, jog, combat, and death ZIPs/videos are retained under
  `assets_src/animgen/slingmaster/blue/{idle,jog,combat,death}/`; the replaced
  16-frame runtime movement sequence is preserved under
  `assets_src/animgen/slingmaster/legacy-move/`.
- Raging Boar idle uses one shared 60-frame transparent 368x301 sequence,
  `anim_character_raging_boar_idle_NNN`, with per-frame garment masks and the
  existing BLUE/RED fabric textures. RED mirrors the BLUE-derived neutral
  frames. Renderer scale `1.22x` restores the previous visible sprite size;
  `37/301` bottom padding preserves the ground anchor. The masks automatically
  cover and neutralize blue-dominant clothing pixels. The original frames ZIP,
  generated video and blue source frame are retained under
  `assets_src/animgen/raging_boar/blue/idle/`.
- Raging Boar movement uses a shared 28-frame transparent 368x301 loop selected
  from the approved 60-frame AnimGen output. Its per-frame garment masks use
  the same BLUE/RED textures and mirrored RED presentation as idle. It retains
  the `1.22x` canvas scale and `37/301` bottom padding; playback advances one
  frame per 33 ms match render tick to preserve the approved roughly 0.92-second
  trot. The original output ZIP, video and blue source frame are retained under
  `assets_src/animgen/raging_boar/blue/move/`.
- Raging Boar attack uses one shared 19-frame transparent 368x301 head-jerk
  sequence with per-frame garment masks and the existing BLUE/RED textures.
  RED mirrors the BLUE-derived neutral frames. It shares the `1.22x` canvas
  scale and `37/301` bottom padding with idle and move, and uses the existing
  immutable `attackProgress` for playback. The original frames ZIP, video and
  blue source frame are retained under `assets_src/animgen/raging_boar/blue/attack/`.
- Raging Boar death uses one shared 24-frame transparent 480x480 sequence:
  the boar bucks, throws its goblin rider, then falls onto its side. Per-frame
  garment masks and the existing BLUE/RED textures are used; RED mirrors the
  BLUE-derived neutral frames. Renderer scale `1.6x` and `98/480` bottom
  padding preserve the visible size and ground anchor. The existing
  non-looping death clock drives playback. The original ZIP, video, source
  frames and padded AnimGen inputs are retained under
  `assets_src/animgen/raging_boar/blue/death/`.
- Demolisher idle now uses one shared 48-frame transparent 256x256 sequence;
  move uses one shared 60-frame transparent 256x256 sequence. Both use
  `anim_character_demolisher_{idle,move}_NNN`, per-frame team-colour masks and
  the configured BLUE/RED textures. RED mirrors the BLUE-derived neutral
  frames instead of loading separate team-specific animation frames. The
  masked blue cloth and barrel panels are neutralized in the shared frames;
  skin, orange fuse and brown equipment remain unchanged. Original source sets
  are retained under `assets_src/animgen/demolisher/{blue,red}/{idle,jog}/`.
  Rendering retains the 2x canvas scale and `75/512` bottom anchor offset.
- Sapper idle and movement use shared transparent 256x256 sequences,
  `anim_character_sapper_idle_NNN` (30 frames) and
  `anim_character_sapper_move_NNN` (15 frames), plus the 15-frame
  `anim_character_sapper_attack_NNN` throw. All three use per-frame garment
  masks and the existing BLUE/RED fabric textures. RED mirrors the
  BLUE-derived neutral frames. Android renders idle and jog at 2x with their
  respective `31/256` and `33/256` bottom padding, avoiding a size pop between
  the states. On arriving at a target, a bomb-carrying Sapper keeps the jog
  frames for four presentation updates, then returns to idle even if the
  simulation remains in `MOVING` during the initial attack delay. Attack
  renders at 2x with `32/256` bottom padding. It releases the bomb when attack
  frame 11 of 15 first appears (about 1.28 seconds into the configured
  1.75-second throw); the flight starts on that transition while the Sapper
  stays in its attack animation through the follow-through. The Sapper then
  enters its return animation. The flight reuses the existing Siege Bomb
  frames at 30 world units from the Sapper to its fortress, Bastion, or boss
  target, follows a flatter 24-world-unit arc, and lasts 500 ms. Simulation
  damage is rolled and applied when the flight reaches its target. A reduced
  half-size Powder Barrel impact animation plays at the same point; its clock
  uses the shared flight duration and pauses with the match.
  Original AnimGen output is retained under
  `assets_src/animgen/sapper/blue/{idle,jog,attack}/`.
- Sapper return presentation uses shared 15-frame 256x256 `turn` and `return`
  sequences with per-frame garment masks and the existing BLUE/RED team
  textures. The renderer plays the turn once when the existing `RETURNING`
  action state begins, then loops the bomb-less cheerful, low-bounce jog;
  simulation movement remains authoritative. Return masks include the head
  wrap in all 15 frames, keeping the team color continuous; masked frame pixels
  are neutralized and each frame covers at least 400 pixels. A per-entity
  presentation clock pauses
  with the match and resets when the Sapper leaves `RETURNING` or the match
  changes. Turn scale interpolates from the attack's 2x to the return's 2.38x
  across its 15 frames; turn uses `29/256` bottom padding and return uses
  `27/256`. Original AnimGen output is retained under
  `assets_src/animgen/sapper/blue/turn/` and
  `assets_src/animgen/sapper/blue/return-cheerful-jog/`; the previous return
  generations are retained under `assets_src/animgen/sapper/blue/return/` and
  `assets_src/animgen/sapper/blue/return-forward-hop/`.
- The Sapper uses the configured 200-world-unit stand-off from a boss or
  enemy fortress before throwing its bomb; fortress approach and attack checks
  share the `FortressHitboxProfile` geometry and apply symmetrically to BLUE
  and RED. When multiple hostile siege objectives are ahead, it chooses the
  one with the nearest approach point.
- Ordinary units cannot target or damage the Sapper, and Demolisher explosions
  exclude it. Physical contact still slows its movement; bosses, catapults,
  spells, and other area effects remain valid damage sources.
- The Demolisher death sequence, its masks, pre-impact presentation and
  archived AnimGen outputs were removed at the user's request. A future
  replacement should use the same 256x256 canvas as the existing idle and move
  animations, which remain unchanged.
- The complete Demolisher forward-throw source is imported as 97 shared
  `anim_character_demolisher_attack_NNN` frames at 256x256, with per-frame
  masks and the existing BLUE/RED team-texture configuration. The original
  full-length video and transparent frame export are retained under
  `assets_src/animgen/demolisher/blue/attack/`; the earlier one-second
  run-only export is not the active attack animation.
- The standalone Demolisher explosion is a shared 20-frame transparent
  256x256 sequence, `anim_ammunition_demolisher_explosion_NNN`; it contains
  only the explosion effect and uses no team-specific mask.
- Demolisher stops at the fortress or Runic Bastion front face, then enters the
  simulation-owned `THROWING` action. It advances 90 world units over 0.5
  seconds while the renderer maps attack progress to source frames 41-50; the
  complete 97-frame source remains available in Studio, but its run-up and
  static held tail are not played at contact. `ExplosionTriggered` is emitted
  at the end of the throw and starts the effect immediately. Unit contacts
  detonate immediately without a throw.
- Defender uses one neutral 256x256 sequence for each state: idle and move have
  60 frames, attack 30, and death 60. Neutral frames were selected from the
  former BLUE sequence; RED is rendered by mirroring the shared frames. The
  RED-specific attack-hand animation is not retained. Team appearance is
  applied at render time from per-frame alpha masks and repeating fabric
  textures configured by `android-app/src/main/assets/animations/defender/palettes.json`.
  The masks also cover the remaining blue-dominant details that showed through
  in gameplay, while leaving skin and gold equipment unchanged.
  Current masks are an automatic color-segmentation draft, not art-approved;
  they now include all blue regions, including the shield field, and may need
  manual cleanup. `TeamTextureBitmapCache` preserves source luminance and alpha
  and uses a 6 MiB LRU for generated frames. Studio's Animations tab previews
  BLUE/RED textures and exposes a red mask overlay. Death playback still uses
  the independent per-unit clock and retains the defeated unit after simulation
  cleanup long enough to play all 60 frames. Since the neutral source is BLUE,
  unmasked equipment details and skin remain unchanged when the RED texture is
  selected.
- Unit sprite and animation bitmaps are cached by the asset catalog; rendering
does not decode the full animation set again for every frame or every unit.
- Realtime AI uses `AiMatchCoordinator` and deterministic, profile-selected
  strategies for artillery, recruitment and wave dispatch. Its reaction
  interval and aim error are bounded by the campaign profile; it uses only
  RED's available supply and has no resource/stat bonuses.
- Recruitment balances the simple profile across affordable types allowed by
  the campaign level. Normal waves gather at least three units, and wave
  readiness uses garrison membership independently of movement, so units
  repositioning inside the garrison can still be dispatched.
- Campaign AI progresses from CADET on levels 1–10 to VETERAN on 11–30 and
  ELITE from level 31. CADET adds aim error of up to ±28° and ±45 power and has
  an 8-second interval between unit recruitments; combat decisions continue
  during that interval.
- BLUE and RED both start with 20 supply and regenerate one supply every three
  seconds, up to a shared cap of 20.
- Unit HP bars use a rounded dark track, 8-unit height, and green above 60%
  health, orange from 30% through 60%, or red below 30%. Fortress health is
  shown only in the match HUD's top panels.
- Enemy units are constrained by an allied-unit debug selector in `DEBUG
TOOLS`. The selector updates the AI's allowed unit definitions at runtime and
requires at least one enabled type. Allied units in the same wave keep a
small minimum world-space separation so faster units can partially overlap
visually but cannot disappear completely into one another; enemy Sapper
contact still slows only the Sapper and does not hard-block melee movement.
- Unit feet are anchored to the renderer's shared `groundTop`/terrain-cap line,
not to the simulation's normalized Y value, so the sprite and cap remain
aligned when the viewport aspect or HUD height changes.

The ammunition control follows the legacy interaction pattern: the bottom
control shows the currently selected ammunition, and tapping it opens a
four-column popup grid. Unavailable or depleted ammunition is dimmed and
disabled; selecting an enabled item updates the selector and sends
`MatchUiAction.SelectAmmo` through the existing ViewModel boundary.

Campaign wind is now passed from `CampaignLevelDefinition.initialWind` through
`MatchViewModel`, `LocalMatchGateway` and `MatchSession` into
`SimulationConfig.windAccelerationX` and
`SimulationConfig.windAccelerationScale`. The simulation uses a physical
scale of `760`; the Android trajectory preview uses the same scale so its
projected deflection matches the stronger projectile response. The snapshot
continues to expose normalized strength values for the HUD. Campaign
definitions currently use deterministic alternating directions and four
low-to-medium strength bands for testable level variation.

Wind is dynamic during gameplay: after an initial 8-second period it changes
through a deterministic 3-second transition, then schedules the next change
after 18–24 seconds. `game-simulation/WindSystem` owns this state so the
Android layer only renders the current snapshot.
The current maximum wind strength is `1.9`. At the HUD's high-wind threshold
(`0.75`) and above, full-power ROCK, SIEGE_BOMB, and POWDER_BARREL shots land
short in a headwind for both teams; medium-strength and calm shots retain
fortress reach. `HeadwindRangeTest` covers both sides and ammunition types.
Projectile simulation and Android's trajectory preview use the same
acceleration scale and per-ammunition wind response.

The HUD is rendered as an overlay on the battlefield rather than as a separate
black strip above the map.

The match aiming presentation uses the shared catapult presentation contract
for the pull-radius circle, trajectory preview and projectile rendering. Its
aim origin is tied to the fortress-relative launch point, not the relocated
catapult sprite; the circle, preview and simulation all consume the same
snapshot anchor. The trajectory preview applies the same scaled projectile
physics as the deterministic simulation. The Android renderer draws the active
projectile, hitbox and trail at the raw snapshot position without a second
render-space offset. The pull-radius circle adapts to the visible viewport and
camera transform so it remains inside the screen. The preview is intentionally
a short sequence of decreasing dots rather than a full-flight line. Active
projectile sprites use a smaller world-space render size and therefore scale
with the battlefield camera zoom.

The match screen exposes a `Show hitboxes` checkbox directly over the
battlefield. It renders the terrain surface, fortress target rectangles,
type-specific unit hitbox rectangles that cover 80% of measured visible body
bounds, Runic Bastion and boss rectangles, and projectile collision circles
using the ammunition `collision.hitRadius` copied into the immutable projectile
snapshot. The `DEBUG` panel retains `SNAPSHOT`, which hides the HUD and
ammunition controls and shows the complete normalized battlefield. Legacy
AI-unit toggles are intentionally not copied because the new match does not
yet expose runtime unit deployment or AI-unit commands.
Projectile-vs-unit collision sweeps each projectile substep against the
bottom-anchored `UnitHitboxProfile` rectangle expanded by its collision radius;
the earliest contact supplies `ProjectileHitEntity` coordinates. Direct-impact
damage is applied to that unit ID even when the contact point lies outside the
unit-anchor splash radius.
Opposing projectiles are advanced in synchronized deterministic substeps and
swept against each other using the sum of their ammunition collision radii.
Their first contact emits `ProjectileResolved(PROJECTILE_COLLISION)` for both
and removes both without triggering impact effects; same-team projectiles pass
through each other.
The overlay also draws the rendered canvas bounds of terrain trees, rocks,
props and relics. These are asset bounds, not gameplay collision shapes:
transparent padding inside a bitmap can make the visible pixels appear offset
from the frame. Tree, rock, prop and relic bounds use distinct debug colors,
and tree bounds include a lower-anchor cross for checking terrain placement.

Catapults are not damage targets. Projectile damage is resolved against the
opposing fortress collision hitbox; the debug overlay therefore does not draw
catapult hitboxes. The fortress hitbox is one rectangle inset to 90% of the
opaque bounds in both left and right fortress sprites. It is scaled from the
1024x768 source canvas and centered on the rendered fortress. Direct hits, area
damage and the debug preview use the same rectangle.

Fortress presentation and collision share `WorldScale`: the current fortress
dimensions are 672x504 world units, with a 470.4-unit half-width for protected
terrain. Demo-map protected foundations cover that full half-width.
In the standard 7200-unit world, fortress centers are x=600 and x=6600;
derived catapult centers are x=490 and x=6710, and fortress-relative projectile
anchors are x=560 and x=6640. The first mapless garrison slot remains 200
world units toward center from its fortress, at x=800 for BLUE and x=6400 for
RED.
Catapult sprites use the fortress presentation scale with a 0.8 size multiplier
in both the match and map editor, giving a render width of 182.4 world units;
the presentation contract positions them 110 world units outward from fortress
centers and 165 units above the authored foundation after the linked fortress
and catapult offsets. The catapult is rendered behind the fortress; the terrain
cap renders in front of the fortress and can conceal its lower edge.
Both fortresses are presented 35 world units lower than their authored ground
foundation. The vertical offset is applied consistently to fortress collision,
catapult positions and FHP; protected terrain and map foundation heights remain
unchanged. Both catapults sit 200 units above that fortress presentation offset
and 70 units farther outward than before. Their launch/aim anchors remain at
the original fortress-relative offsets (`±40` X and `-360 * worldHeight / 4800`
Y from the presented foundation), with a clamp above local ground if necessary.
Any future fortress translation or size change must apply the same transform to
its catapult, FHP and associated mage placement across all maps and biomes.
The web editor preview uses the same frozen geometry and draw order.
Simulation `FortressSnapshot` values carry each fortress center X and
foundation Y; `RenderStateMapper` forwards them, and the Android renderer maps
the sprite and alpha-bounds hitbox through the same world-to-view transform.
Mapless fortress and catapult placements start from the same configured
reference height, then apply their respective `+35` and `+35 - 200` world-Y
presentation offsets. The aim origin remains fortress-relative.
Initial battlefield framing remains at 1x and waits for a non-zero viewport.

## Battlefield rendering performance

An active Level 5 emulator profile on 2026-11-03 identified repeated PNG
decoding from `BattlefieldRenderer.drawMapDecorations` through
`BattlefieldAssetCatalog.mapDecoration` and `loadBitmap` on the `onDraw` path.
That path is now backed by an asynchronous, `allocationByteCount`-weighted
cache owned by `BattlefieldAssetCatalog` and capped at 8–64 MiB (one eighth of
the runtime heap, clamped). Animation frame sequences also load on demand,
share in-flight requests and prefetch two following frames. The decoder uses a
bounded 1–2 thread executor with a 128-task queue, and `BattlefieldView` cancels
pending loads on detach.

On the same emulator, warmed Level 5 PSS fell from 723,980 KiB to 280,364 KiB
(61.3%); native heap fell from 660,845 KiB to 229,232 KiB (65.3%). The
main-thread steady-state profile no longer showed decoration PNG decoding or
team-texture recoloring. Three 10-second frame samples measured 28.5–28.7 FPS;
frame-time percentiles varied, with p95 at 25–53 ms and p99 at 53–73 ms. The
29 FPS/p95 targets therefore were not met consistently. The remaining sampled
cost was primarily emulator QEMU/Skia GL work on `RenderThread`; no physical
device was profiled. Some static biome assets still decode during catalog
construction.
Ancient War Oak idle and attack requests prefetch two frames ahead; while the
requested frame is pending, the renderer holds the last ready frame for the
same boss across idle/attack transitions, including its layout metadata,
instead of switching to static art or disappearing. This affects only
presentation and does not change `BossPresentationClock` timing.
Debug builds log a unit sprite fallback only when the renderer draws its
colored circle instead of a bitmap. Filter Logcat with
`adb logcat -s UnitAnimationFallback`; each record includes unit/type/team,
action and animation state, requested frame index, frame/cache status and
asset keys for the animation and fallback sprite. `CACHE_MISS_AFTER_READY`
means the frame had been ready earlier but is no longer present in the cache;
`QUEUE_REJECTED` means the bounded decoder rejected the request. Repeated
fallbacks with the same cause are logged once until the sprite recovers or the
diagnostic state changes.
Before `MatchCommand.Start`, `MatchScreenController` preloads one pinned
fallback for each selected BLUE unit type and each RED unit type allowed by the
scenario. A loading overlay reports progress and offers retry/back on asset
failure; retry clears cached decode failures only for the required fallback
keys. `BattlefieldRenderer` holds the last complete `UnitDrawableFrame` per
match generation/entity in a 4 MiB access-order LRU weighted by bitmap
allocation size; evicted or first-use entries fall back to the pinned sprite.
Debug-only `unit_sprite_frame_held` records distinguish `PENDING` from
`CACHE_MISS_AFTER_READY`. Pixel 8 Level 13 testing observed both states held
with a ready pinned fallback and no circle-fallback record.
The baseline, measurements and remaining limitations are recorded in
[`docs/performance/battlefield-rendering-optimization-plan.md`](../performance/battlefield-rendering-optimization-plan.md).

## Data flow

```text
User input
  → MatchUiAction
  → MatchViewModel
  → LocalMatchGateway
  → MatchSession
  → simulation
  → MatchSnapshot
  → RenderStateMapper
  → MatchHudView / BattlefieldView
```

The UI never sends a modified snapshot back to the simulation. Gameplay changes
must go through commands and domain/application boundaries.

## Important files

| File | Purpose |
|---|---|
| `AGENTS.md` and `docs/agent-context-index.md` | Repository instructions and curated Markdown context loaded by `/loadContext` |
| `docs/architecture/architecture.md` | Clean Architecture rules and migration decisions |
| `android-app/.../MainActivity.kt` | Thin Android entry point |
| `android-app/.../navigation/AppScreen.kt` | Screen identity contract |
| `android-app/.../navigation/AppNavigator.kt` | Navigation and back stack |
| `android-app/.../navigation/ScreenHost.kt` | Active screen container |
| `android-app/.../screens/splash/SplashScreen.kt` | Startup splash with the game logo and AFACODE company logo |
| `android-app/.../screens/dashboard/DashboardScreen.kt` | Dashboard layout, profile summary, navigation, reset and selected-language flag control |
| `docs/systems/dashboard-screen.md` and `docs/systems/dashboard-screen-implementation-prompt.md` | Dashboard presentation boundaries, approved assets and implementation requirements |
| `android-app/.../screens/campaign/CampaignScreen.kt` | Full-screen chapter-map carousel, progression HUD, markers, and Start Level flow |
| `android-app/.../screens/campaign/CampaignChapterProgressMapper.kt` | Campaign progress to visible chapter and marker states |
| `game-campaign/.../campaign/CampaignChapterCatalogRepository.kt` | Shared JSON chapter metadata loading |
| `game-campaign/.../campaign/CampaignMapLayoutRepository.kt` | Validated normalized campaign map layout resources |
| `android-app/.../screens/campaign/CampaignMapPresentationCatalog.kt` | Campaign asset-key to Android drawable mapping |
| `android-app/.../screens/campaign/CampaignMapView.kt` | Cropped map rendering, landmarks, state plaques, and status art |
| `game-campaign/.../campaign/CampaignChapterRegistry.kt` | Canonical chapter ranges, biomes, and landmark kinds |
| `studio/web/src/tabs/campaign/CampaignTab.tsx` | Campaign marker editor UI |
| `studio/web/src/tabs/campaign/CampaignMapCanvas.tsx` | Framed campaign map preview and drag positioning |
| `studio/server/src/services/campaignMapCatalog.ts` | Safe chapter/layout and campaign asset API |
| `game-application/.../progression/PlayerProgressResetRepository.kt` | Application port for resetting local player progress |
| `android-app/.../persistence/DataStorePlayerProgressResetRepository.kt` | Atomic reset adapter for the shared local Preferences DataStore |
| `game-application/.../tutorial/TutorialEngine.kt` | Deterministic tutorial state machine and signal processing |
| `game-application/.../tutorial/TutorialRegistries.kt` | Mechanic/event/milestone authoring IDs derived from their canonical owners |
| `game-application/src/main/resources/tutorial/tutorial-catalog.json` | Versioned tutorial content, target IDs and registered IDs; v1 content is `match.basics` |
| `android-app/.../persistence/DataStoreTutorialProgressRepository.kt` | Terminal tutorial status persistence and schema validation |
| `android-app/.../tutorial/TutorialHost.kt` | Lifecycle host, screen signals, overlay effects and campaign replay |
| `android-app/.../tutorial/TutorialTargetRegistry.kt` | Screen-owned target providers and exact dynamic-instance resolution |
| `android-app/.../tutorial/TutorialHintView.kt` | Compact Hint card using shared HUD frame and existing button assets |
| `android-app/.../tutorial/TutorialHintPlacer.kt` | Centered placement in the widest fitting dimmed side region |
| `studio/server/src/services/tutorialCatalog.ts` | Studio tutorial validation and expected-hash atomic writes |
| `studio/web/src/tabs/tutorials/TutorialsTab.tsx` | Typed Tutorial content editor |
| `game-application/.../progression/PlayerProgressionUseCases.kt` | Local profile initialization and snapshot validation |
| `android-app/.../persistence/DataStorePlayerProgressionRepository.kt` | Versioned profile storage |
| `android-app/.../persistence/DataStoreLoadoutRepository.kt` | Versioned campaign-level and demo loadout storage |
| `android-app/.../screens/loadout/LoadoutViewModel.kt` | Async loadout state and guarded commit |
| `android-app/.../screens/match/MatchScreen.kt` | Match screen boundary |
| `android-app/.../ui/MatchScreenController.kt` | Match composition and lifecycle |
| `android-app/.../ui/MatchHudView.kt` | Top rail, timer, wind, fortress health, Retreat and pause controls |
| `android-app/.../ui/AmmunitionPanelView.kt` | Three-slot ammunition selector |
| `android-app/.../ui/UnitPanelView.kt` | Supply, unit deployment and wave controls |
| `android-app/.../ui/SpellPanelView.kt` | Loadout spell slots and Mana orb |
| `android-app/.../ui/ManaOrbView.kt` | Dynamic liquid-style Mana presentation |
| `android-app/.../ui/MatchFeedbackToastView.kt` | Transient text-only spell feedback with fade-out |
| `android-app/.../ui/BattlefieldView.kt` | Battlefield interaction and draw entry point |
| `android-app/.../ui/BattlefieldRenderer.kt` | Battlefield draw orchestration |
| `docs/performance/battlefield-rendering-optimization-plan.md` | Measured Android rendering baseline, implementation results and remaining performance limits |
| `docs/performance/battlefield-rendering-implementation-prompt.md` | Copy-ready implementation task for the rendering optimization |
| `android-app/.../ui/BattlefieldCameraController.kt` | Camera, zoom and pan |
| `android-app/.../ui/MatchScreenController.kt` | Match composition, lifecycle and debug panel |
| `android-app/.../ui/AimGestureController.kt` | Aiming gesture lifecycle |
| `android-app/.../ui/RenderStateMapper.kt` | Snapshot-to-render mapping |
| `game-application/.../MatchSession.kt` | Application match lifecycle |
| `game-application/.../MatchReplay.kt` | In-memory replay recording and playback |
| `game-application/.../AiMatchCoordinator.kt` | AI lifecycle and decision cadence |
| `game-application/.../LocalMatchGateway.kt` | Android/application boundary |
| `game-ai/.../AiAgent.kt` | Profile tuning and strategy composition |
| `game-ai/.../AiStrategies.kt` | Strategy contracts, registry and built-in strategies |
| `game-contracts/.../AiProfile.kt` | Typed AI profile selection |
| `docs/systems/ai-boss-spell-improvement-plan.md` and prompt | Implemented central-boss trajectory targeting and spell-use policies for AI |
| `game-simulation/.../DeterministicMatchSimulation.kt` | Deterministic match execution |
| `game-contracts/.../MatchSnapshot.kt` | Immutable gameplay read model |

## Known decisions

- **Gameplay prompts:** For a new game, core loop, or substantial gameplay
  change, check for a defined player loop, success/failure conditions,
  difficulty progression, responsive controls, readability and feedback, and
  scope priorities. Flag important omissions; ask a focused question only
  when the missing decision changes behavior or scope. Do not apply this
  checklist to small, unambiguous technical fixes.
- **Unit purchase icons:** `UnitPanelView` keeps all five buttons at 48dp and
  uses 1dp image padding for the Slingmaster (4dp for the others) so its
  smaller artwork has a matching visible size without cropping the icon.
- **Map JSON campaign migration:** campaign geometry is loaded from the
  bundled schema-1 map repository. Chapter 1 Levels 1–10 have dedicated JSON
  maps; levels without a dedicated map use the intentional `demo-map`
  transition fallback. There is no fallback to old Kotlin geometry.
- **Map editor export:** the web and Kotlin codecs export only the shared map
  contract. Editing phase, terrain tiles, catapult positions and camera
  anchors are not serialized.
- The demo match duration is five minutes.
- Wind uses low, medium and high visual indicators for left/right direction.
- Projectile trails are keyed by projectile identity, not team label, so a new
  projectile cannot inherit the previous projectile's trail.
- `BattlefieldView` uses the explicit fortress-relative `anchorPosition` for
  `SlingshotAim`, the trajectory preview, and projectile starts; this remains
  independent of the relocated catapult bitmap center. The legacy
  `muzzlePosition()` offset was removed, while the Android renderer keeps the
  active flight and trail in anchor space.
  Preview timing and point density are presentation-only (`36` points at
  `1/16` second intervals); the deterministic simulation remains the source
  of truth for the fired projectile.
- Camera panning must be distinguished from aiming release so `ACTION_UP` fires
  only when the gesture was an aim gesture.
- Pinch zoom anchors the same battlefield point beneath the gesture focus
  (`ScaleGestureDetector.focusX/Y`) and is capped at a 4x view scale. Confirmed
  manual pan or zoom keeps the chosen framing across match-phase changes, but
  automatic tracking resumes when the next BLUE projectile launches. A pan
  touch that ends before the drag threshold does not disable tracking, and a
  match restart resets the manual override even if projectile IDs are reused.
  Automatic projectile tracking raises zoom to at least 1.25x, then restores
  the pre-follow scale while the camera returns to the tracked team's catapult.
  A manual zoom during tracking cancels that pending automatic restoration.
  Aiming power uses a screen-space radius based on 25% of viewport width,
  capped at 260 pixels and clipped to reachable space around the launch
  anchor. The visible aiming circle and power saturation use the same radius.
  Pull length saturates at 100% without clamping its direction. A live power
  percentage accompanies the trajectory preview.
- Soil textures repeat at a base tile width of 256 view units in both the
  Android battlefield and web map preview. Android tiles preserve the source
  aspect ratio and repeat vertically rather than stretching to the soil depth.
- Unit health bars use the rounded track, 8-unit height and health-ratio colors.
  Fortress health is shown only in the top HUD panels; compact reload
  indicators sit beside their catapults.
- Raging Boar idle, move and attack use 368x301 canvases; death uses a
  480x480 canvas to fit the buck-and-fall motion. State-specific render scales
  and bottom padding preserve visible size and the ground baseline. RED uses
  horizontally mirrored shared frames and masks.
- Match ammunition slots with no remaining stock or an active reload are
  disabled. A different ready type can still be selected while the current
  type is reloading.
- Terrain impact detection samples the projectile's full movement interval and
  binary-searches the first terrain crossing, rather than checking only the
  final position of a simulation tick. This also handles a projectile that
  starts inside the sampled surface, exits it while rising and later returns.
- Ammunition damage profiles keep separate `unitDamage` and `fortressDamage`
  values and separate falloff radii, even when a type currently uses the same
  value for both target classes.
- `POWDER_BARREL` currently deals up to 120 damage within a 220-world-unit
  blast radius, with unit damage falling off by distance. It creates a
  150-world-unit crater with depth 90 and can damage allied units but not the
  firing team's fortress. Its inventory remains limited to three shots with a
  6.5-second reload.
- The ammunition catalog contains Rock, Siege Bomb, Powder Barrel, Fire Rain
  and Plague Cauldron; Cluster Bomb and its fragment-only projectile metadata
  and rendering have been removed. Rock deals 50 damage to units and
  fortresses, and Siege Bomb deals 100 fortress damage with a 2-second reload.
  Fire Rain's direct impact deals 20 unit / 10 fortress damage within a
  70-world-unit radius; its nine-second field ticks every 0.5 seconds for
  30 unit / 10 fortress damage. Plague Cauldron ticks for 8 unit damage without
  harming fortresses. Fire Rain splits at its flight apex into its continuing
  parent projectile and eight independently simulated fragments (four per
  side); the profile is defined in the ammunition flight catalog and published
  as a `ProjectileSplit` event.
- FIRE_RAIN uses one neutral AnimGen presentation set shared by both teams:
  24 container-flight frames (`anim_ammunition_fire_rain_flight_000`–`23`), 12 split-flash
  frames (`anim_ammunition_fire_rain_split_flash_000`–`11`), 24 fragment-flight frames
  (`anim_ammunition_fire_rain_fragment_flight_000`–`23`), and 24 fire-field frames
  (`anim_ammunition_fire_rain_field_000`–`23`). All are transparent 512×512 PNGs under
  `android-app/src/main/res/drawable-nodpi/`; each original ZIP and MP4 is
  preserved in its corresponding `assets_src/ammunition/fire-rain/` phase
  directory. The latest field refresh uses `field_000` as its only image input;
  impact style is described in text to avoid mixing the field and explosion
  compositions. Its source ZIP/MP4 are
  `animgen-field-loop-24-frames.zip` and
  `animgen-field-loop-video-preview.mp4`.
- PLAGUE_CAULDRON uses a 24-frame transparent 768×576 impact sequence for both
  the cauldron breakup and lingering poison cloud; no separate cloud animation
  is loaded. It transitions from the flight cauldron to a cloud-only final
  frame. Soft alpha feathering over the outer 12% horizontally and 8%
  vertically prevents impact fragments from ending abruptly at the canvas
  edge; the asset test checks transparent edges and a safely inset final cloud.
  The original AnimGen ZIP/MP4 and feathered frame ZIP are preserved under
  `assets_src/ammunition/plague-cauldron/impact/`. The impact grows from the
  cauldron size to a visible cloud footprint of about 600×450 world units,
  overlays units at 50% opacity, then loops mature impact frames until the
  three-second effect fades; its balance profile applies 20 unit damage per
  one-second tick. The presentation clock pauses with the match and follows the
  wind-drifted effect along the terrain; the cauldron's drift rate
  is 75% of the wind-derived rate. Its gameplay and lingering radii are both
  300 world units, matching the cloud's approximate 600-unit visible width.
- The user supplied an isolated 1254×1254 RGBA Fire Rain shard image generated
  in a separate tool. It was uploaded as the fragment-flight first frame; the
  composite ammunition icon was not sent to AnimGen for this phase. The
  approved 45-credit generation and preview succeeded; 24 sequential 512×512
  RGBA PNG frames are imported as `anim_ammunition_fire_rain_fragment_flight_000.png` through
  `_23.png`. ZIP integrity passed; no frame touches a canvas edge and the
  minimum alpha-bound margin is 162 pixels. The original ZIP and MP4 are
  preserved under `assets_src/ammunition/fire-rain/fragment-flight/`. The
  `BattlefieldAssetCatalog` strictly loads all four FIRE_RAIN sequences and
  reports a phase/index-specific error for missing, invalid, or extra frames;
  unknown ammunition animations fail explicitly instead of falling back to
  ROCK. `RenderStateMapper` carries every matching `ProjectileSplit` and
  active FIRE_RAIN `EffectSnapshot`. A view-owned presentation clock hides the
  parent projectile and its trail after the split, assigns fragment animation
  by child ID, independently animates split flashes and fields, freezes during
  match/activity pause or view detachment, and resets on match identity/
  generation changes. View detachment preserves presentation IDs for
  reattachment. The renderer draws all phases through the existing battlefield
  camera; the fire-field canvas is rendered at 4× the gameplay diameter to
  account for transparent padding, with its visible lower alpha bound aligned
  to terrain. Frames 0–1 ignite, frames 2–17 loop the continuous burn, and
  frames 18–23 fade during the final 500 ms selected from
  `EffectSnapshot.remainingMilliseconds`. Mapper, clock, and PNG-set tests
  cover these contracts; FIRE_RAIN uses launch speed multiplier 8 and
  horizontal fragment spread per step 0.09, and its ground fire lasts
  9 seconds with the existing 500 ms tick interval.
- All projectile collision radii are half their previous values, including
  the default fortress collision margin (23 world units); impact and damage
  radii are unchanged.
- ROCK impact uses 32 transparent 512×474 frames with a compact tan-grey dust
  burst and subtle shockwave. Every frame has transparent canvas edges, which
  the dedicated asset test checks. The original AnimGen ZIP and MP4 are
  preserved under `assets_src/ammunition/rock/impact/`. Runtime sizing remains
  unchanged: the rock matches flight size through frame 8 and expands from
  breakup frame 9, avoiding an apparent size jump before impact.
- SIEGE_BOMB renders at 18 world units in flight and 54 world units on impact;
  these are presentation sizes and do not affect collision or damage.
- Siege Bomb flight now uses the approved 32-frame transparent AnimGen
  source sequence at 512×586 under the existing
  `anim_ammunition_siege_bomb_flight_NNN` names. Android runtime frames are
  downsampled to the previous 138×158 dimensions with premultiplied alpha; the
  renderer remains at 18 world units. The original source frames and ZIP/MP4
  remain in `assets_src/ammunition/siege-bomb/flight/`, while old runtime
  frame copies were removed at the user's request. The approved 32-frame
  impact sequence remains at 54 world units; its 256×192 source frames are
  fitted to the 248×181 runtime canvas, then uniformly scaled to a centered
  245×179 content area for transparent edge margins. Source ZIP/MP4 remain in
  `assets_src/ammunition/siege-bomb/impact/`.
  `SiegeBombAnimationAssetsTest` enforces both sequence counts, dimensions,
  alpha channels, and transparent edge margins.
- The AI only considers ammunition with positive fortress damage when choosing
  a shot against a fortress. Entity-impact presentation uses the collision
  coordinates from `ProjectileHitEntity`.
- Unit balance is centralized in `game-balance.json` revision
  `game-balance-20`. Current profiles: Sapper 20 HP and 100 siege damage;
  Defender 60 HP, 20 unit damage and 10 fortress damage; Demolisher 25 HP;
  Raging Boar 80 HP and 35 unit/fortress damage; Slingmaster 40 HP, 20 unit
  damage and 10 fortress damage. Stable unit identifiers remain in `UnitIds`.
- Demo matches configure the BLUE player fortress with 5,000 maximum health
  (ten times the standard 500), while the RED fortress and non-demo matches
  retain 500 maximum health. The value is passed through the application
  gateway into `SimulationConfig`.
- Projectile and impact rendering must not clamp world Y to the fixed
  `groundTop` screen line. Such clamping freezes falling projectiles at one
  screen height and makes their remaining horizontal movement appear as
  level flight.
- System status bar and Back handling use modern AndroidX APIs.
- The engine and simulation remain independent of Android.

## Known incomplete areas

- Player profile DataStore schema v2 includes LifeState; per-level Loadout
  persistence remains schema v1. First-run progression values are Fortress
  Shield, zero gold, and zero limited-ammunition/special-spell stock, with 5/5
  base lives. The screen supports interactive
  selection, normalized-loadout status, item details and guarded commit.
  Campaign progression and Haste/Heal milestone persistence are implemented;
  TutorialSystem v1 handles the approved `match.basics` catalog, terminal
  DataStore progress, Android target/overlay integration, and Studio editing;
  other tutorial content remains unapproved. ShopSystem passes an immutable
  player inventory snapshot into each campaign match and settles successful
  BLUE ammunition uses back to the profile.
- RewardSystem is implemented for campaign-level gold rewards: a BLUE win
  grants 100 gold, with configurable achievement entries for a direct enemy
  unit hit (10), a win within 120 simulation seconds (25), an untouched own
  fortress (25), and a consecutive direct enemy-fortress hit streak (10 for
  hit two, 20 for hit three, then +10 per hit). Streak order is projectile
  resolution order; hits on a shield or bastion do not count. Reward settlement
  atomically saves the profile balance, campaign progress, milestone IDs and
  receipt. Demo/non-win runs pay nothing, completed levels cannot be retried,
  and older completions without receipts are not paid retroactively. Shop
  purchases/stock settlement are separate from RewardSystem; kill bonuses and
  other reward types remain out of scope.
  During the match, direct enemy-unit and qualifying fortress-streak bonuses
  show a one-second rising `+X OrCoins` label at the hit location; labels are
  provisional until a BLUE win. The fortress streak is labeled “Fortress
  combo” in the popup, which uses a translucent gold-bordered reward panel
  over a dark scrim.
- `CastSpell` is implemented for `FORTRESS_SHIELD`, HASTE and `RUNIC_BASTION`,
  including mana validation, replay, typed results and Android presentation.
  The other eight spell effects are not implemented; AI can use the three
  implemented effects situationally. HASTE's
  approved AnimGen world-space visual is integrated into Android and rendered
  behind moving HASTED units.
- ShopScreen is a functional local shop; ResultScreen remains a placeholder.
- The Shop visual-concept brief is `docs/systems/shop-screen-mockup.agp`; its
  exact 1671 × 941 background reference, including the seller, is
  `assets_src/shop/screen-concepts/shop_background_reference.png`. This is a
  scenery source; the runtime Shop uses its drawable copy as a separate
  background layer. The UI layout reference is
  `assets_src/shop/screen-concepts/shop_ui_reference.png`; use it for
  composition, panel hierarchy and proportions, not as a flattened runtime
  asset or a source of offer data. It depicts a third ARTIFACTS tab and a
  mixed-category grid; the implemented Shop has only SPELLS and AMMUNITION
  tabs and displays one category at a time. The legacy shop background
  contains a different embedded seller and must not be combined with the
  saved scenery reference.
- `ResultScreen` remains a placeholder; match results are still shown by the
  existing match presentation. Campaign progress is local-only and has no
  cloud synchronization or legacy-install migration.
- Navigation is implemented as a lightweight single-activity screen host; it
  can later be replaced by Android Navigation or Compose without changing the
  game modules.
- No network, login, matchmaking or server architecture is in scope.

## Commands

From the repository root:

```bash
./gradlew test assembleDebug --quiet
git diff --check
```

The repository's intended development branch is `develop`.

## Urkaaaz Studio

`studio/` is a local developer tool (npm workspaces `server` + `web`), separate
from the game modules; the plan lives in
`docs/architecture/studio-architecture.md`. The animation visualizer, asset
index and Map/Campaign, Balance, Progress, Tutorials and Typography tabs are
implemented. Studio uses a dependency-free Node server (`node src/main.ts`,
loopback-only, rejects non-loopback `Host` headers) exposing `GET /api/health`
(version, repo root, git branch, working-tree state), and a React/Vite shell
with Maps/Campaign/Balance/Progress/Tutorials/Typography/Animations tabs. Maps
hosts the migrated profile editor; its local API lists, validates, reads and
saves campaign maps. API contracts live in
`studio/server/src/contracts` and are imported by the web app as types via
`@studio/contracts`. Studio reports git state but never commits or switches
branches. Run it with
`cd studio && npm run studio`; it is outside `./gradlew test assembleDebug`,
so validate it with `npm test && npm run lint` in `studio/`.

The Maps tab lives in `studio/web/src/tabs/maps/` and preserves the former
editor's domain operations, JSON codec, Canvas renderer, viewport transforms,
undo/redo and focused tests. `GET /api/maps` lists the union of campaign and
Android map files; `GET /api/maps/{id}` returns the campaign contents and a
hash of both copies; `PUT /api/maps/{id}` validates the document and updates
both copies only when the submitted hash is current. A mismatch returns `409`.
The server validates with the same TypeScript codec and domain validator used
by the frontend. `POST /api/maps/validate` exposes validation independently.
Draft autosave remains local and does not replace repository files.
`GET /api/assets/terrain/index` builds the old decoration index from
`game-assets` plus approved Android relic drawables; `/api/assets/terrain/{path}`
streams PNGs directly from those source directories. The former standalone
`map-editor-web/` and `scripts/sync-assets.mjs` were removed.
Keep the editor store's `load` callback stable: the Maps tab's repository/draft
initialization effect depends on it, so recreating it can rerun draft restoration
when the repository-map selector changes. Canvas image drawing also waits for
decoded image dimensions; broken cache entries must stay on the fallback path.

The read-only animation visualizer is implemented: `GET /api/animations`
parses `anim_<category>_<target>_<type>[_<variant>]_<frame:3>.png` files in
`android-app/src/main/res/drawable-nodpi` (variant = trailing `blue`/`red`;
target = longest prefix listed in `studio/config/animations.json`, otherwise the
last token is the type and `targetConfigured=false`; non-contiguous frames
become `issues`), and `GET /api/animations/{id}/frames/{n}` streams a PNG with
path-traversal checks. The Animations UI separates sequences into Units,
Spells, Ammunition and Bosses tabs, while retaining the shared preview and team-texture
controls. Bosses use the `boss` category and
`anim_boss_<presentationKey>_idle_000.png`; the server compares boss balance
profiles with available sprite sequences and returns `catalogIssues` for
missing art. `studio/config/animations.json` is maintained by hand:
add new targets there and list sequences without a runtime loader in
`withoutLoader` (currently `anim_ammunition_fire_rain_impact`). Single-frame
boss idles have a static loader; multi-frame boss idles are runtime-loaded only
when their target is listed in `runtimeBossIdleTargets`; this includes Ancient
War Oak, Burntwood Warden and the Luminous Mycelium Siege Lord. Other boss
states are runtime-loaded only when their exact sequence IDs appear in
`runtimeBossSequences`: Boulderbloom's `walk`, `attack_left` and campaign-only
`campaign_idle`; Luminous Mycelium Siege Lord's `attack_left`, `attack_right`,
`death` and `hit_overlay`; and Ancient War Oak's `attack_left`, `attack_right`
and `death`.
Burntwood Warden's match idle is a 4-second, 60-frame 512×512 RGBA loop with
pulsing embers, nearby sparks and a subtle eye blink. Frames run from
`anim_boss_burntwood_warden_idle_000` through
`anim_boss_burntwood_warden_idle_059`. Measured frame and reference-art bounds
preserve the existing sprite size and alignment despite transparent padding;
the original AnimGen ZIP and preview are in
`assets_src/animgen/bosses/burntwood_warden/idle/`.
Level 45 uses the Luminous Mycelium Siege Lord presentation without changing
the existing central-objective profile. It has a 75-frame idle, two 60-frame
directional attacks, a 60-frame death sequence and a 12-frame unit-hit overlay.
The overlay starts at attack frame 24 using target IDs and impact-delay metadata
from `BossUnitAttackStarted`. The simulation still re-evaluates targets and
applies damage on the original impact tick; the added event metadata is only
used to synchronize presentation.
Campaign marker idles are stored separately from match idles: Oak reuses its
existing idle, while Boulderbloom's 32 480×480 frames are decoded on demand
through a bounded cache and never enter the battlefield renderer. The left
attack uses the anatomical right branch-arm, visible on screen-left; both
attacks share the 60-frame 512×384 contract.

The Balance tab edits the single schema 8 source
`game-domain/src/main/resources/balance/game-balance.json`, which owns boss,
unit, ammunition, spell and mana profiles plus shared runtime economy, physics,
combat, AI strategy/profile, reward and campaign values. Sparse
`runtime.campaign.fortressHealthOverrides` entries configure BLUE and RED
maximum HP independently by global campaign level; unset sides inherit
`runtime.fortresses.standardMaximumHealth`. The same campaign section owns
`contentAvailability`, with one nullable first-unlock level for every canonical
unit, ammunition type and spell. Campaign scenarios and Haste/Heal milestone
availability project those values; their completion rewards remain at levels 5
and 7, and campaign thresholds do not gate Shop purchases. Studio's Runtime →
Campaign editor exposes those thresholds; bundled unit availability begins at
DEFENDER level 2, SAPPER 5, DEMOLISHER 8, RAGING_BOAR 11 and SLINGMASTER 13. It
also shows effective HP, marks inherited values, and removes/reset overrides
without requiring chapter map artwork. In `MatchScenario`, null unit
availability means unrestricted; an explicit empty list means no units are
available to either team. Campaign level 1 uses that empty list, and its loadout
may commit no unit types while the AI continues catapult decisions only.
`CampaignLevelDefinition`
places the selected level's optional overrides in `MatchScenario`;
`MatchSession` resolves host/demo override first, then scenario override, then
the global standard, and records effective values in replay configuration.
Snapshot `maxHealth` drives the existing HUD. Demo's 5,000 BLUE / 500 RED
values remain independent.
Limited ammunition prices are the nullable `shopCostGold` field. The global
`runtime.combat.gameplaySpeedMultiplier` defaults to 1.2 (range 1.0–1.5) and
scales unit/mobile-boss movement and projectile flight time, including
fragments, without scaling match clocks, reloads or cooldowns. `GET /api/balance`
returns exact file content and SHA-256, `POST /api/balance/validate` performs
strict structural, range and stable-ID coverage validation, and
`PUT /api/balance` writes atomically only when `expectedHash` is current. A changed
document must advance `balanceRevision`; the editor automatically bumps a
trailing revision number.
The Typography tab edits locale-specific Android `dimen` resources for 106
interactive labels. Entries are grouped by Common and screen, and repeated
string resources use distinct control IDs when their contexts need independent
sizes. The server validates XML and writes all three locales atomically behind
one SHA-256 hash without changing localized string text.

The Balance UI presents all existing schema 8 fields through Bosses, Units,
Ammunition, Spells & Mana and Runtime tabs; it does not expose a JSON text
editor. Profile identifiers and list structure remain fixed. Incomplete
numeric drafts do not become zero values, validation errors are linked to
field paths, and an external-write `409` preserves the draft until explicit
reload. `MatchSnapshot` exposes the validated multiplier to Android's
`RenderState` so locomotion animations can follow movement speed; attack/death
animations and the Sapper bomb-flight overlay remain on their existing clocks.
The application loader creates one immutable `GameBalanceConfig` for the
bundled resource and passes its typed catalogs to simulation, AI, loadout,
progression and Android presentation projections. `UnitIds`, `AmmunitionType`
and `SpellType` retain stable identifiers only; balance values are not copied
into those enums or behavior classes. Match snapshots and replay configuration
retain the loaded revision and file hash; there is no hot reload.
`runtime.aiStrategy.specialSpellStockPerMatch` sets RED's per-match stock for
each level-available special spell. Runtime wallet snapshots expose remaining
stock, while BLUE inventory remains independent.

The Progress tab edits
`game-application/src/main/resources/progression/developer-progress.json`.
It defines the campaign level to make available, lives, gold, and whether to
apply the preset on the next debug app launch. `fieldsToApply` selects which
values the Android adapter writes, so changing only the campaign level
preserves the player's existing lives and gold. A newly revised, queued preset
is applied once to the local DataStore; release builds ignore it. Explicitly
applying the lives field updates the canonical LifeState, including its
regeneration timer and grants; the Dashboard reads lives from the dedicated
LifeSystem summary instead of the developer preset API.
The bundled queued preset currently applies level 21 and 10,000 gold on the next
debug app launch, replacing the persisted gold balance once.

The team-texture animation renderer is shared by units: it combines one neutral
frame sequence per state with per-frame alpha masks and a BLUE/RED texture
configuration in `android-app/src/main/assets/animations/<unit>/`. RED mirrors
the shared neutral frames and masks before applying its texture. The Defender
uses this for idle, move, attack and death; Demolisher uses it for idle (48
shared 256x256 frames), move (60), and attack (97).
Demolisher's masks cover its blue-dominant cloth and barrel panels; blue sources
were neutralized in those masked pixels, while skin and equipment remain
unchanged. Studio's `teamTextureTargets` configuration marks shared sequences
and previews both textures plus a mask overlay. Gameplay selects throw frames
41–50 from the complete 97-frame attack source, skipping its run-up and held
tail; the full source remains available in Studio. Demolisher has no character
death sequence, and its separate 20-frame explosion is team-neutral. This is
presentation only and does not own simulation state.

## BossSystem

`game-simulation/BossSystem` owns runtime for the central objective and mobile
siege boss. `MatchScenario.bossEncounter` selects a typed profile, spawn ratio
and victory rule; `MatchSession` loads the shared `GameBalanceConfig` through
the application balance repository and passes that same configuration into
deterministic simulation and AI. Levels 5–50
have profiles and assets; levels 51–54 remain playable without bosses, and the
campaign frontier stops at 54 until encounters for level 55 onward are
complete. Boss sprites and optional idle sequences are mapped by
`presentationKey`. Ancient War Oak uses a 75-frame, 5.042-second neutral
idle loop; its original video and 1024px frame archive are retained in
`assets_src/animgen/bosses/ancient_war_oak/idle/`, while Android decodes
384px runtime frames on demand through the bounded shared asynchronous bitmap
cache. It prefetches two frames ahead and retains the last ready frame, with
its own layout, across idle/attack transitions. Normalized source/output art
bounds preserve the visible sprite size and root baseline despite the
transparent expansion canvas. The Oak's collision is 432x576 world units,
narrower than the visible tree; its presentation scale is 5/3 to preserve the
previous rendered size while letting melee units approach inside its 780-unit
attack range. Animation timing is presentation-only and pauses with the match.
The Oak's unit attack has 60-frame `attack_right` and `attack_left` sequences
(4.042 seconds, 512x384, impact at frame 34), and its non-looping death sequence
has 60 frames over 4 seconds on a 512x384 canvas. `BossAttackBalance.windupSeconds`
(2.291 s for the Oak, from `BossAttackAnimationTiming`) delays damage so it
lands on the impact frame, while the cooldown keeps elapsing during the
wind-up so attack cadence is unchanged. `MatchEvent.BossUnitAttackStarted`
(with `targetTeam`) triggers the presentation; `RenderStateMapper` maps RED to
`BossAttackDirection.RIGHT` and BLUE to `LEFT`. Both directions are runtime
loaded; the left sequence uses the anatomical right branch-arm visible on
screen-left. After any boss defeat, Android focuses the camera with a 1.18x
zoom and delays the result popup until the death presentation completes. Bosses
without a death sequence hold their available art for the shared 4-second
window. Original outputs live in
`assets_src/animgen/bosses/ancient_war_oak/attack-right/` and
`assets_src/animgen/bosses/ancient_war_oak/attack-left/`; the death sequence
is in `assets_src/animgen/bosses/ancient_war_oak/death/`. Unit attack reach
against a boss grows by formation rank times the shared formation spacing;
their world positions remain unchanged, and units engaged with another target
do not count toward that rank.

Chapter 1's Level 10 final boss is Boulderbloom, a stone-and-root colossus,
documented in
[`docs/systems/green-frontier-chapter1-final-boss-art.agp`](../systems/green-frontier-chapter1-final-boss-art.agp).
The supplied reference at `assets_src/bosses/green_frontier_chapter1_boss_reference.png`
has a baked checkerboard and is design reference only. A supplied RGBA image
has been proportionally fitted with transparent padding to
`assets_src/bosses/green_frontier_chapter1_final_boss.png` at 1145x1374, with
its feet aligned to a 12px bottom margin. Level 10 maps to `presentationKey`
`boulderbloom`; Android displays the static sprite while stationary and the
32-frame, 4-second transparent walk loop while marching or enraged. Original
AnimGen outputs are in
`assets_src/animgen/bosses/green_frontier_chapter1_final_boss/walk-left/`.
The boss also has one 45-frame, 3-second `attack_left` sequence, triggered by
the existing unit-attack presentation event; no gameplay timing or balance was
changed. Its original ZIP/MP4 are in
`assets_src/animgen/bosses/green_frontier_chapter1_final_boss/attack-left/`.
The imported frames are unmodified for in-game evaluation; frames 022–031 touch
the lower canvas edge and frame 044 has a 2px left alpha margin. Level 50 still
maps to Thorncrown. Mobile siege bosses are RED allies: RED units and damage
cannot target or damage them, and they attack only active BLUE units before
reaching the BLUE gate. Central objectives remain contestable by both teams.

## Push workflow

The project slash command `/push` is defined in
`.github/skills/push/SKILL.md`. Before a commit, it updates relevant knowledge
Markdown files with durable facts about the changes, then runs the validation
gate and pushes `develop` using the configured project GitHub account.

## Map authoring

Map authoring decisions are documented in `docs/map-editor/design.md`,
`docs/map-editor/risks.md` and `docs/map-editor/web-migration-plan.md`.

The map editor is the Maps tab in Studio, not a standalone Vite app. It shares
the strict versioned `MapDefinition` JSON shape, stores draft autosaves in
browser `localStorage`, and saves validated map definitions through Studio's
local API into both repository copies. It uses `game-assets` directly through
the server asset routes. Terrain and decoration editing are continuous;
ordinary decorations use independent world-space `Y` values, adjustable by
drag or the numeric field; terrain edits do not move them. Relics retain their
positions and soil constraints. The TypeScript validator
matches the Kotlin runtime limits required by map generation, including
20/40-unit sample spacing and a maximum 200-unit adjacent-height delta. The
Debug panel can toggle a live world-coordinate readout beside the mouse cursor;
coordinates account for the current viewport zoom and pan.
Wheel zoom applies to the background and world layers together. Dragging empty
canvas pans the viewport, while Shift-drag or middle-button drag pans over
objects; Fit restores the default viewport. The separate whole-map vertical
position adjustment moves map content against the fixed world backdrop.

`studio/web/src/tabs/maps/domain/randomMap.ts` contains the pure seeded
generator. The Maps toolbar exposes independent Terrain intensity and
Decoration density controls and **Random Map**. Terrain intensity is a
world-unit amplitude slider from 100 to 600 with default 160; decoration
density remains Low/Medium/High (default Medium) with counts 3–6/7–11/12–18.
The middle third of the world remains within about 40 units of the baseline.
New ordinary decorations initially use terrain
surface Y, which remains a freely editable world coordinate. Each generation
is one undoable draft operation, keeps the selected biome and existing Relics,
and stores its seed and generator version in `generationMetadata`; it never
writes files until explicit Save.
**Show cap**/**Hide cap** is presentation-only state and does not change the
map document or dirty status.

During terrain editing, the web editor displays draggable terrain contour
nodes at roughly 200 world-unit intervals. Dragging a node applies a smooth,
distance-weighted vertical displacement to nearby terrain over three node
intervals in each direction, preserving the existing profile while reducing
sharp local changes. A drag is one undoable operation. Nodes inside protected
foundation zones are omitted, the influence does not cross those zones, and
the denser serialized terrain samples remain the simulation-facing
representation.

The web editor's protected foundation ground runs from the outer world edge to
the fortress approach on both sides: BLUE reaches `x=0`, RED reaches
`worldWidth`, and each front edge extends at least 320 world units beyond the
fortress footprint toward the battlefield center. Front edges are rounded
outward to the terrain sample grid so the full protected span has flat samples;
contour control points are omitted throughout both foundations. New maps start
with a fully flat terrain profile at the fortress foundation
height. Cap visibility, presets and editor selection do not enter exported map
JSON.

Map decorations are authored only from map object data; the renderer no longer
adds a second hard-coded decoration layout. Green Frontier tree, rock and prop
resources use the full `terrain_green_frontier_<category>_<variant>` naming
convention, and map decoration variants are selected deterministically from
the map object ID. The terrain cap is drawn after map decorations and relics
so it covers their buried lower edges.

`MapDefinitionValidator` is the single semantic map validator used by the
repository before a match starts. It validates ordinary decoration bounds and
transforms without requiring contact with the terrain or flat terrain beneath
them; Relics remain constrained to the soil. Editor feedback does not replace
this runtime gate.

## Map editor vertical slice

- Fortress Shield dome art (77 credits, AnimGen Seedance 2.0 fast, first and
  last frame both the user's dome PNG, `alpha_key`): 24 RGBA 640×480 frames
  imported as `anim_spell_fortress_shield_dome_000`–`23` and loaded strictly by
  `BattlefieldAssetCatalog.fortressShieldDomeFrames`. The renderer stretches the
  visible dome bounds (`FortressShieldPresentation`) over the
  `FortressShieldGeometry` ellipse, loops one frame per 6 render ticks and
  keeps a fixed paint alpha independent of shield HP. Soil is redrawn over the
  shield sprite within its bounds, clipped to the terrain surface. The user
  accepted known `alpha_key` artifacts. `SpellPanelView` shares the ammunition
  reload shade to cover the shield icon from top down in proportion to lost HP;
  it clears when the shield is inactive. The approved Fortress Shield hit
  flash is a second 24-frame RGBA 640×480 sequence in
  `anim_spell_fortress_shield_hit_000`–`23`; it plays once on `ShieldDamaged` and returns
  to idle. `RenderStateMapper` routes the hit by fortress team, and the
  renderer mirrors only the blue/left fortress hit sequence because incoming
  enemy projectiles strike its right side. The preview has a colored halo
  outside the dome and some silhouette/position drift in middle frames; the
  user approved it. The first hit-flash generation (also 77 credits) was
  rejected for opaque/clipped frames; the approved retry cost 77 credits.
  Both originals are in `assets_src/spells/fortress-shield/` by animation.
  The AnimGen MCP could not be authorized (the server rejected the Copilot
  app's OAuth client metadata URL), so the REST API with the private key file
  was used.

Map authoring uses the shared `MapDefinition` contract and
`MapDefinitionValidator`, and stores schema-1 JSON. Studio keeps autosaved
drafts in browser `localStorage`; saving through its API updates the campaign
resource and Android asset map together after TypeScript validation and a
pair-hash check. The sole editor is the Maps tab in `studio/web/src/tabs/maps`. The former
Kotlin map-editor domain, format and Java2D rendering modules were removed
after migration; there is no desktop UI or desktop asset adapter.
The map canvas projects world X and Y independently to the viewport, matching
the match renderer rather than letterboxing the canonical world aspect ratio.
It draws fortresses at `672 × 504` world units and catapults at `182.4` world
units wide, using the shared presentation offsets; decoration and relic render
sizes remain screen-space values like the in-game renderer.
