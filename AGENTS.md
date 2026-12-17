# Brand New World (NeoForge 1.21.1 backport)

Minecraft Java mod that combines the owner's two world generation mods into one:

- **Ocean islands** (from Legacy Islands, `github.com/joaopedroforte/legacy-islands`): the overworld
  ground becomes an endless ocean of independent islands built from square pieces on a grid, with
  natural coasts and islets.
- **Sky islands** (from Sky Archipelago, `github.com/joaopedroforte/sky-archipelago`): floating
  islands of cave-free vanilla terrain in layers in the sky, each taking its terrain and biomes from
  a far away part of a tamed "island world".

This branch (`1.21.1`) is the backport of the 26.3 version on `main` to NeoForge for Minecraft
1.21.1. The island layouts (`IslandLayout`, `SkyLayout`, `SkyIsland`), the settings and the
settings screen options are the same code as on `main`; only the parts that talk to Minecraft were
adapted. Keep features in step with `main` unless the owner asks otherwise.

Current version: 1.0.1 for Minecraft 1.21.1, on NeoForge.
Repository: `github.com/joaopedroforte/brand-new-world`, branch `1.21.1`.

## Project rules

- Everything in the repository (code, comments, commits, PRs, releases, README) is in English.
- README: describe features vaguely, without exposing numeric values, and without emojis.
- Code: readable, short comments, no emojis, tabs for indentation.
- No external libraries or dependencies.
- Server-side only. Client code (settings screen, world creation hook) must only load on the client.
- Generation must stay fast and compatible with biome and structure mods and datapacks.
- The mod declares itself incompatible with `legacy_islands` and `sky_archipelago`, since it
  contains both.

## Toolchain

- Minecraft 1.21.1 (Mojang names, parameters unnamed), Java 21, Gradle 9.9.3 wrapper.
- NeoForge 21.1.268 with ModDevGradle 2.0.150. Versions live in `gradle.properties`.
- `META-INF/accesstransformer.cfg` makes `DensityFunctions$Noise` and `$ShiftedNoise` public, so the
  rewrites can recognise the noises.

Build with `./gradlew build`. Gradle needs a Java 21 toolchain; when none is installed, point it at
one with `-Porg.gradle.java.installations.paths=<jdk>`. Output:
`build/libs/brand-new-world-neoforge-<version>+1.21.1.jar`. There are no automated tests in the
repository.

## Layout

```
src/main/java/com/brandnewworld/
  BrandNewWorld.java            ids and logger
  WorldSetup.java               decides per dimension which islands it gets (Plan), loads world settings
  WorldRandomState.java         interface added to RandomState (sky layout)
  ShiftedContext.java           a sampling position moved to an island's own place, keeps the blender
  SpotCache.java                per thread memo of the last column lookups (pure, results unchanged)
  config/WorldSettings.java     all options, JSON read/write, clamping
  config/BrandNewWorldConfig.java  global config file holder
  client/ConfigScreen.java      settings screen (sections declared in SECTIONS, rows in a scrolling list)
  neoforge/                     entry point and config screen registration
  sea/                          ocean islands: IslandLayout, IslandDensityFunction, IslandRewriteRule
  sky/                          sky islands: SkyLayout, SkyIsland, SkyTerrainFunction, SkyClimateFunction,
                                SkyRewriteRule, SkyInstall, IslandWorldRewrite, IslandNoiseFunction,
                                IslandWorldFunction
  mixin/ChunkMapMixin           plans the islands around RandomState.create in the ChunkMap constructor
  mixin/RandomStateMixin        applies the plan to the router before NoiseWiringHelper wires it; sky layout storage
  mixin/NoiseBasedChunkGeneratorMixin  keeps carvers out of sky islands (carving mask, require 0)
  mixin/CarvingMaskAccessor     reads the extra mask of a carving mask
  mixin/PlayerRespawnLogicMixin rejects spawn columns whose top is a sky island (require 0)
  mixin/client/WorldCreationUiStateMixin  "Customize" button for noise based world types (require 0)
src/main/resources/
  brand_new_world.mixins.json, META-INF/neoforge.mods.toml, META-INF/accesstransformer.cfg,
  assets/brand_new_world/lang/en_us.json and pt_br.json
```

## How it fits together

1.21.1 has no density function compiler: a `RandomState` wires its noise router once
(`NoiseRouter.mapAll(NoiseWiringHelper)`), the biome sampler and every `NoiseChunk` map that wired
router again (`mapAll`, children first) to add their caches and interpolators.

1. `ChunkMapMixin` asks `WorldSetup.prepare` for a `Plan` (noise based overworld only; settings from
   `<world>/brand_new_world.json`, else the global config when the dimension has no saved chunks,
   else nothing), and creates the `RandomState` with the plan in a thread local.
2. `RandomStateMixin` wraps the router wiring: `Plan.apply` rewrites the unwired router, then
   Minecraft wires the result, so terrain, biomes, aquifers, structures and the spawn search all see
   the islands. The wiring visitor is also used to wire the two terrains the sky layout measures.
3. Sky islands (`SkyInstall`): finds the cave-free terrain (`sloped_cheese`; holder names are lost
   while walking a tree, so registry candidates are compared by content), builds the island world
   versions of terrain and climate (`IslandWorldRewrite.of`, wrapped in `IslandWorldFunction`, which
   only `net.minecraft` visitors can enter), creates `SkyLayout`, and builds a router whose final
   density is `max(vanilla, interpolated sky terrain)` (Minecraft adds the beardifier on top) and
   whose six biome parameters are `SkyClimateFunction`s.
4. Ocean islands: the sea rule (`IslandRewriteRule`, a visitor) runs last over the whole router and
   wraps every vanilla climate noise function (`Noise`/`ShiftedNoise`, with its shift inputs) in an
   `IslandDensityFunction`. The sky islands stay out of its reach, the ground below them follows it,
   and the sky layout measures the ground through the same rule.

Island samples read the terrain at a moved position through `ShiftedContext`. NoiseChunk caches
check the context, so moved samples are computed directly and stay correct.

Sky options map onto `SkyLayout` as on `main`. The layout probes both terrains every 16 blocks
across and 8 up, column by column from the top down to the surface.

Global config: `config/brand_new_world.json`; world copy: `<world>/brand_new_world.json`. Missing
fields take their defaults. Every option needs a `brand_new_world.config.<key>` label and
`.tooltip`, in `en_us` and `pt_br`.

## Verifying changes

Checked on a dedicated server started with `./gradlew runServer` (EULA accepted in `run/`, RCON on to
send commands): a world with a fixed seed, a square of chunks force loaded and saved, then the region
files read with a small NBT reader kept out of the repository. Checks used for 1.0.1:

- Both kinds of islands, sky islands only, and both off: the log reports what was enabled, no
  errors; ocean biomes dominate at sea level with ocean islands on, floating islands with tops in
  the configured range, no air pockets inside sky islands (carvers kept out), the spawn on the
  ground, many biomes on the islands.
- Hooks applied: `-Dmixin.debug.export=true` on the server run, then `javap` on `run/.mixin.out`.
- Performance: Minecraft's `/jfr start` and `/jfr stop`, comparing the chunk generation times per
  status against the same world with both kinds of islands off (noise and surface close to vanilla,
  biomes and light somewhat slower), plus `jdk.ExecutionSample` to confirm the mod's own code is
  not a hot spot.

Run checks with `nice -n 10`, and build with `--max-workers=<half the cores>`. The client (settings
screen, world creation button) has not been tested in game yet.

## Releasing

When the owner asks for a release: `nice -n 10 ./gradlew clean build`, then
`gh release create v<version>+1.21.1 build/libs/<jar> --title "Brand New World <version> for NeoForge 1.21.1" --notes-file <notes> --target 1.21.1`.
Release notes are in English, without emojis or attribution, list the changes and the jar, and say
what happens to existing worlds.
