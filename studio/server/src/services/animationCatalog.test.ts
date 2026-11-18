import { describe, expect, it } from "vitest";
import {
  animationFramePath,
  buildAnimationCatalog,
  parseAnimationConfig,
  readAnimationCatalog,
  teamAnimationMaskPath,
  teamTexturePath,
  type AnimationConfig,
} from "./animationCatalog.ts";
import { resolveRepoRoot } from "./repoRoot.ts";

const config: AnimationConfig = parseAnimationConfig({
  targets: {
    character: ["defender", "demolisher", "raging_boar", "sapper", "slingmaster"],
    spell: ["fortress_shield", "haste"],
    ammunition: ["fire_rain", "rock"],
    boss: ["ancient_war_oak", "boulderbloom", "thorncrown"],
  },
  teamTextureTargets: ["defender", "demolisher", "sapper", "slingmaster"],
  runtimeBossIdleTargets: ["ancient_war_oak"],
  runtimeBossSequences: [
    "anim_boss_boulderbloom_campaign_idle",
    "anim_boss_boulderbloom_attack_left",
    "anim_boss_boulderbloom_walk",
    "anim_boss_ancient_war_oak_attack_left",
    "anim_boss_ancient_war_oak_attack_right",
    "anim_boss_ancient_war_oak_death",
  ],
  withoutLoader: ["anim_ammunition_fire_rain_impact"],
});

const frames = (stem: string, count: number, start = 0) =>
  Array.from({ length: count }, (_, i) => `${stem}_${String(start + i).padStart(3, "0")}.png`);

function sequenceOf(stem: string, count = 2) {
  const catalog = buildAnimationCatalog(frames(stem, count), config);
  expect(catalog.invalidFiles).toEqual([]);
  expect(catalog.catalogIssues).toEqual([]);
  return catalog.sequences[0];
}

describe("buildAnimationCatalog", () => {
  it("parses character sequences with team variants and compound targets", () => {
    expect(sequenceOf("anim_character_raging_boar_attack_red", 3)).toMatchObject({
      id: "anim_character_raging_boar_attack_red",
      category: "character",
      target: "raging_boar",
      type: "attack",
      variant: "red",
      frameIndices: [0, 1, 2],
      targetConfigured: true,
      hasRuntimeLoader: true,
      issues: [],
    });
  });

  it("treats sequences without a team token as neutral", () => {
    expect(sequenceOf("anim_character_slingmaster_move")).toMatchObject({ target: "slingmaster", type: "move", variant: null });
  });

  it("marks configured neutral character sequences for team-texture preview", () => {
    expect(sequenceOf("anim_character_demolisher_idle", 48)).toMatchObject({
      target: "demolisher",
      type: "idle",
      variant: null,
      supportsTeamTexture: true,
    });
    expect(sequenceOf("anim_character_sapper_idle", 30)).toMatchObject({
      target: "sapper",
      type: "idle",
      variant: null,
      frameIndices: Array.from({ length: 30 }, (_, index) => index),
      supportsTeamTexture: true,
    });
    expect(sequenceOf("anim_character_sapper_move", 15)).toMatchObject({
      target: "sapper",
      type: "move",
      variant: null,
      frameIndices: Array.from({ length: 15 }, (_, index) => index),
      supportsTeamTexture: true,
    });
    expect(sequenceOf("anim_character_sapper_attack", 15)).toMatchObject({
      target: "sapper",
      type: "attack",
      variant: null,
      frameIndices: Array.from({ length: 15 }, (_, index) => index),
      supportsTeamTexture: true,
    });
    expect(sequenceOf("anim_character_sapper_turn", 15)).toMatchObject({
      target: "sapper",
      type: "turn",
      variant: null,
      frameIndices: Array.from({ length: 15 }, (_, index) => index),
      supportsTeamTexture: true,
    });
    expect(sequenceOf("anim_character_sapper_return", 15)).toMatchObject({
      target: "sapper",
      type: "return",
      variant: null,
      frameIndices: Array.from({ length: 15 }, (_, index) => index),
      supportsTeamTexture: true,
    });
    for (const type of ["idle", "move", "attack", "death"]) {
      expect(sequenceOf(`anim_character_slingmaster_${type}`, 2)).toMatchObject({
        target: "slingmaster",
        type,
        variant: null,
        supportsTeamTexture: true,
      });
    }
  });

  it("keeps compound types for spells and ammunition", () => {
    expect(sequenceOf("anim_ammunition_fire_rain_fragment_flight")).toMatchObject({ target: "fire_rain", type: "fragment_flight" });
    expect(sequenceOf("anim_spell_fortress_shield_dome")).toMatchObject({ category: "spell", target: "fortress_shield", type: "dome" });
    expect(sequenceOf("anim_spell_haste_orbiting_chevron")).toMatchObject({ target: "haste", type: "orbiting_chevron" });
  });

  it("parses static boss sprites as neutral single-frame sequences", () => {
    expect(sequenceOf("anim_boss_thorncrown_idle", 1)).toMatchObject({
      category: "boss",
      target: "thorncrown",
      type: "idle",
      variant: null,
      targetConfigured: true,
    });
  });

  it("flags team variants on boss sequences", () => {
    expect(sequenceOf("anim_boss_thorncrown_idle_blue", 1).issues)
      .toContain("Boss sequences cannot have team variants");
  });

  it("marks configured multi-frame boss idles as runtime-loaded", () => {
    expect(sequenceOf("anim_boss_thorncrown_move", 3)).toMatchObject({
      hasRuntimeLoader: false,
    });
    expect(sequenceOf("anim_boss_thorncrown_idle", 3)).toMatchObject({
      hasRuntimeLoader: false,
    });
    expect(sequenceOf("anim_boss_ancient_war_oak_idle", 75)).toMatchObject({
      hasRuntimeLoader: true,
    });
  });

  it("marks only explicitly listed non-idle boss sequences as runtime-loaded", () => {
    expect(sequenceOf("anim_boss_ancient_war_oak_attack_right", 60)).toMatchObject({
      target: "ancient_war_oak",
      type: "attack_right",
      hasRuntimeLoader: true,
    });
    expect(sequenceOf("anim_boss_ancient_war_oak_attack_left", 60)).toMatchObject({
      target: "ancient_war_oak",
      type: "attack_left",
      hasRuntimeLoader: true,
    });
    expect(sequenceOf("anim_boss_boulderbloom_walk", 32)).toMatchObject({
      target: "boulderbloom",
      type: "walk",
      frameIndices: Array.from({ length: 32 }, (_, index) => index),
      hasRuntimeLoader: true,
    });
    expect(sequenceOf("anim_boss_boulderbloom_attack_left", 45)).toMatchObject({
      target: "boulderbloom",
      type: "attack_left",
      frameIndices: Array.from({ length: 45 }, (_, index) => index),
      hasRuntimeLoader: true,
    });
    expect(sequenceOf("anim_boss_boulderbloom_campaign_idle", 32)).toMatchObject({
      target: "boulderbloom",
      type: "campaign_idle",
      frameIndices: Array.from({ length: 32 }, (_, index) => index),
      hasRuntimeLoader: true,
    });
    expect(sequenceOf("anim_boss_ancient_war_oak_attack_up", 60)).toMatchObject({
      hasRuntimeLoader: false,
    });
    expect(sequenceOf("anim_boss_ancient_war_oak_death", 60)).toMatchObject({
      target: "ancient_war_oak",
      type: "death",
      hasRuntimeLoader: true,
    });
  });

  it("reports profiles with no static idle sprite even when other states exist", () => {
    const catalog = buildAnimationCatalog(frames("anim_boss_new_boss_move", 2), config, [{
      id: "boss.mobile-new.level-55",
      presentationKey: "new_boss",
    }]);

    expect(catalog.catalogIssues).toEqual([{
      path: "bosses.boss.mobile-new.level-55.presentationKey",
      message: "No boss animation or static frame is registered for 'new_boss'",
    }]);
  });

  it("prefers the longest configured target", () => {
    const longest = parseAnimationConfig({ targets: { ammunition: ["fire", "fire_rain"] } });
    const catalog = buildAnimationCatalog(frames("anim_ammunition_fire_rain_field", 1), longest);
    expect(catalog.sequences[0]).toMatchObject({ target: "fire_rain", type: "field" });
  });

  it("marks sequences without a runtime loader", () => {
    expect(sequenceOf("anim_ammunition_fire_rain_impact")).toMatchObject({ hasRuntimeLoader: false });
  });

  it("falls back to the last token for unconfigured targets and flags them", () => {
    expect(sequenceOf("anim_character_new_unit_move_blue")).toMatchObject({
      target: "new_unit",
      type: "move",
      variant: "blue",
      targetConfigured: false,
    });
  });

  it("reports non-contiguous frame indices as issues", () => {
    const catalog = buildAnimationCatalog(
      [...frames("anim_character_defender_idle_blue", 2), "anim_character_defender_idle_blue_004.png"],
      config,
    );
    expect(catalog.sequences[0].frameIndices).toEqual([0, 1, 4]);
    expect(catalog.sequences[0].issues).toHaveLength(1);
  });

  it("lists anim files that break the naming convention and ignores other files", () => {
    const catalog = buildAnimationCatalog(
      ["anim_character_defender_move_blue_1.png", "anim_unit_x_move_000.png", "Anim_character_x_000.png", "icon.png", "anim_character_defender_move_blue_000.png"],
      config,
    );
    expect(catalog.invalidFiles).toEqual(["anim_character_defender_move_blue_1.png", "anim_unit_x_move_000.png"]);
    expect(catalog.sequences.map(sequence => sequence.id)).toEqual(["anim_character_defender_move_blue"]);
  });
});

describe("animationFramePath", () => {
  it("builds a padded path inside the drawable directory", () => {
    expect(animationFramePath("/repo", "anim_spell_haste_orbiting_chevron", 7)).toBe(
      "/repo/android-app/src/main/res/drawable-nodpi/anim_spell_haste_orbiting_chevron_007.png",
    );
    expect(animationFramePath("/repo", "anim_boss_thorncrown_idle", 0)).toBe(
      "/repo/android-app/src/main/res/drawable-nodpi/anim_boss_thorncrown_idle_000.png",
    );
  });

  it("rejects traversal, unknown categories and invalid indices", () => {
    expect(animationFramePath("/repo", "anim_spell_../../secret", 0)).toBeNull();
    expect(animationFramePath("/repo", "icon_haste", 0)).toBeNull();
    expect(animationFramePath("/repo", "anim_spell_haste", -1)).toBeNull();
    expect(animationFramePath("/repo", "anim_spell_haste", 1000)).toBeNull();
    expect(animationFramePath("/repo", "anim_spell_haste", 1.5)).toBeNull();
  });

  it("builds team mask paths only for supported animation types", () => {
    expect(teamAnimationMaskPath("/repo", "anim_character_demolisher_idle", 7)).toBe(
      "/repo/android-app/src/main/assets/animations/demolisher/masks/idle/007.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_demolisher_move", 7)).toBe(
      "/repo/android-app/src/main/assets/animations/demolisher/masks/move/007.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_sapper_move", 7)).toBe(
      "/repo/android-app/src/main/assets/animations/sapper/masks/move/007.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_sapper_attack", 7)).toBe(
      "/repo/android-app/src/main/assets/animations/sapper/masks/attack/007.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_raging_boar_attack", 18)).toBe(
      "/repo/android-app/src/main/assets/animations/raging_boar/masks/attack/018.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_raging_boar_death", 23)).toBe(
      "/repo/android-app/src/main/assets/animations/raging_boar/masks/death/023.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_slingmaster_death", 23)).toBe(
      "/repo/android-app/src/main/assets/animations/slingmaster/masks/death/023.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_sapper_turn", 7)).toBe(
      "/repo/android-app/src/main/assets/animations/sapper/masks/turn/007.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_sapper_return", 7)).toBe(
      "/repo/android-app/src/main/assets/animations/sapper/masks/return/007.png",
    );
    expect(teamAnimationMaskPath("/repo", "anim_character_../../secret_idle", 0)).toBeNull();
    expect(teamAnimationMaskPath("/repo", "anim_character_demolisher_idle", 1000)).toBeNull();
  });
});

describe("teamTexturePath", () => {
  it("loads configured textures for each team and rejects invalid inputs", async () => {
    const root = await resolveRepoRoot();
    expect(await teamTexturePath(root, "defender", "blue")).toContain(
      "/android-app/src/main/assets/animations/defender/",
    );
    expect(await teamTexturePath(root, "demolisher", "red")).toContain(
      "/android-app/src/main/assets/animations/defender/",
    );
    expect(await teamTexturePath(root, "sapper", "blue")).toContain(
      "/android-app/src/main/assets/animations/defender/",
    );
    expect(await teamTexturePath(root, "slingmaster", "blue")).toBe(
      await teamTexturePath(root, "defender", "blue"),
    );
    expect(await teamTexturePath(root, "slingmaster", "red")).toBe(
      await teamTexturePath(root, "defender", "red"),
    );
    expect(await teamTexturePath(root, "../secret", "blue")).toBeNull();
    expect(await teamTexturePath(root, "demolisher", "green")).toBeNull();
  });
});

describe("repository animation catalog", () => {
  it("follows the naming convention and has no unconfigured targets", async () => {
    const catalog = await readAnimationCatalog(await resolveRepoRoot());
    expect(catalog.sequences.length).toBeGreaterThan(0);
    expect(catalog.invalidFiles).toEqual([]);
    expect(catalog.catalogIssues).toEqual([]);
    expect(catalog.sequences.filter(sequence => sequence.issues.length > 0).map(sequence => sequence.id)).toEqual([]);
    expect(catalog.sequences.filter(sequence => !sequence.targetConfigured).map(sequence => sequence.id)).toEqual([]);
    expect(catalog.sequences.find(sequence => sequence.id === "anim_character_demolisher_idle")).toMatchObject({
      supportsTeamTexture: true,
      variant: null,
      frameIndices: Array.from({ length: 48 }, (_, index) => index),
    });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_character_sapper_idle")).toMatchObject({
      supportsTeamTexture: true,
      variant: null,
      frameIndices: Array.from({ length: 30 }, (_, index) => index),
    });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_character_sapper_move")).toMatchObject({
      supportsTeamTexture: true,
      variant: null,
      frameIndices: Array.from({ length: 15 }, (_, index) => index),
    });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_character_sapper_attack")).toMatchObject({
      supportsTeamTexture: true,
      variant: null,
      frameIndices: Array.from({ length: 15 }, (_, index) => index),
    });
    for (const [type, count] of [
      ["idle", 60],
      ["move", 16],
      ["attack", 27],
      ["death", 30],
    ] as const) {
      expect(catalog.sequences.find(sequence => sequence.id === `anim_character_slingmaster_${type}`))
        .toMatchObject({
          target: "slingmaster",
          type,
          variant: null,
          supportsTeamTexture: true,
          hasRuntimeLoader: true,
          frameIndices: Array.from({ length: count }, (_, index) => index),
        });
    }
    expect(catalog.sequences.find(sequence => sequence.id === "anim_boss_ancient_war_oak_idle"))
      .toMatchObject({
        category: "boss",
        target: "ancient_war_oak",
        type: "idle",
        variant: null,
        frameIndices: Array.from({ length: 75 }, (_, index) => index),
        targetConfigured: true,
        hasRuntimeLoader: true,
      });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_boss_ancient_war_oak_attack_right"))
      .toMatchObject({
        category: "boss",
        target: "ancient_war_oak",
        type: "attack_right",
        frameIndices: Array.from({ length: 60 }, (_, index) => index),
        targetConfigured: true,
        hasRuntimeLoader: true,
      });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_boss_ancient_war_oak_attack_left"))
      .toMatchObject({
        category: "boss",
        target: "ancient_war_oak",
        type: "attack_left",
        frameIndices: Array.from({ length: 60 }, (_, index) => index),
        targetConfigured: true,
        hasRuntimeLoader: true,
      });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_boss_ancient_war_oak_death"))
      .toMatchObject({
        category: "boss",
        target: "ancient_war_oak",
        type: "death",
        frameIndices: Array.from({ length: 60 }, (_, index) => index),
        targetConfigured: true,
        hasRuntimeLoader: true,
      });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_boss_boulderbloom_campaign_idle"))
      .toMatchObject({
        category: "boss",
        target: "boulderbloom",
        type: "campaign_idle",
        frameIndices: Array.from({ length: 32 }, (_, index) => index),
        targetConfigured: true,
        hasRuntimeLoader: true,
      });
    expect(catalog.sequences.find(sequence => sequence.id === "anim_boss_boulderbloom_attack_left"))
      .toMatchObject({
        category: "boss",
        target: "boulderbloom",
        type: "attack_left",
        frameIndices: Array.from({ length: 45 }, (_, index) => index),
        targetConfigured: true,
        hasRuntimeLoader: true,
      });
    expect(catalog.sequences.filter(sequence => sequence.category === "boss")).toHaveLength(20);
    expect(catalog.sequences.filter(sequence => sequence.category === "boss"))
      .toEqual(expect.arrayContaining([
        expect.objectContaining({
          target: "luminous_mycelium_siege_lord",
          type: "death",
          frameIndices: Array.from({ length: 60 }, (_, index) => index),
          targetConfigured: true,
          hasRuntimeLoader: true,
        }),
        expect.objectContaining({
          target: "luminous_mycelium_siege_lord",
          type: "attack_right",
          frameIndices: Array.from({ length: 60 }, (_, index) => index),
          targetConfigured: true,
          hasRuntimeLoader: true,
        }),
        expect.objectContaining({
          target: "luminous_mycelium_siege_lord",
          type: "attack_left",
          frameIndices: Array.from({ length: 60 }, (_, index) => index),
          targetConfigured: true,
          hasRuntimeLoader: true,
        }),
        expect.objectContaining({
          target: "luminous_mycelium_siege_lord",
          type: "idle",
          frameIndices: Array.from({ length: 75 }, (_, index) => index),
          targetConfigured: true,
          hasRuntimeLoader: true,
        }),
        expect.objectContaining({
          target: "luminous_mycelium_siege_lord",
          type: "hit_overlay",
          frameIndices: Array.from({ length: 12 }, (_, index) => index),
          targetConfigured: true,
          hasRuntimeLoader: true,
        }),
        expect.objectContaining({
          target: "thorncrown",
          type: "idle",
          frameIndices: [0],
          targetConfigured: true,
        }),
      ]));
  });
});
