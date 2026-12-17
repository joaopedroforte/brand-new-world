# Brand New World

Minecraft Java mod that combines the owner's two world generation mods into one:

- **Ocean islands** (from Legacy Islands, `github.com/joaopedroforte/legacy-islands`): the overworld
  ground becomes an endless ocean of independent islands built from square pieces on a grid, with
  natural coasts and islets.
- **Sky islands** (from Sky Archipelago, `github.com/joaopedroforte/sky-archipelago`): floating
  islands of cave-free vanilla terrain in layers in the sky, each taking its terrain and biomes from
  a far away part of a tamed "island world".

Both are on by default and each can be turned off in the settings. With default settings the
output is identical to Legacy Islands 1.6.0 and Sky Archipelago 1.1.0 installed together (and
each switch alone equals the matching mod alone); keep it that way unless the owner asks for a
change in generation. The detailed design notes of each generator live in the CLAUDE.md of the
original repositories; the code here is the same code under new packages.

Current version: 1.0.1 for Minecraft 26.3, on Fabric and NeoForge.
Repository: `github.com/joaopedroforte/brand-new-world`, default branch `main`.

## Project rules

- Everything in the repository (code, comments, commits, PRs, releases, README) is in English.
- README: describe features vaguely, without exposing numeric values, and without emojis.
- Code: readable, short comments, no emojis, tabs for indentation.
- No external libraries or dependencies. Fabric does not need Fabric API; Mod Menu is optional
  (compile-only).
- Server-side only. Client code (settings screen, world creation hook) must only load on the client.
- Generation must stay fast and compatible with biome and structure mods and datapacks.
- The mod declares itself incompatible with `legacy_islands` and `sky_archipelago` (Fabric `breaks`,
  NeoForge `incompatible`), since it contains both.

## Toolchain

- Minecraft 26.3 (unobfuscated, Mojang names), Java 25, Gradle 9.9.3 wrapper.
- Fabric: Loader 0.20.1, Loom 1.19.7, Mod Menu 21.0.2 from the Modrinth maven (compile-only).
- NeoForge: 26.3.0.119 with ModDevGradle 2.0.150.
- Versions live in `gradle.properties`.

Build both jars with `./gradlew build` (set `JAVA_HOME` to a Java 25 JDK if none is installed).
Output: `fabric/build/libs/brand-new-world-fabric-<version>+26.3.jar` and
`neoforge/build/libs/brand-new-world-neoforge-<version>+26.3.jar`. There are no automated tests in
the repository.

## Layout

```
common/src/main/java/com/brandnewworld/
  BrandNewWorld.java            ids, logger, key of the former Legacy Islands noise settings
  WorldSetup.java               decides per dimension which islands to install, loads world settings
  WorldRandomState.java         interface added to RandomState (compiler, sky layout)
  WorldCompiler.java            interface added to DensityFunctionCompiler (sky rule, sea rule)
  SpotCache.java                per thread memo of the last column lookups (pure, results unchanged)
  config/WorldSettings.java     all options, JSON read/write, clamping
  config/BrandNewWorldConfig.java  global config file holder
  client/ConfigScreen.java      settings screen (sections declared in SECTIONS)
  sea/                          ocean islands: IslandLayout, IslandDensityFunction, IslandRewriteRule
  sky/                          sky islands: SkyLayout, SkyIsland, SkyTerrainFunction, SkyClimateFunction,
                                SkyRewriteRule, SkyInstall, IslandWorldRewrite, IslandNoiseFunction,
                                IslandWorldFunction
  mixin/ChunkMapMixin           wraps RandomState.create in the ChunkMap constructor, calls WorldSetup
  mixin/DensityFunctionCompilerMixin  sky rule at getSampler HEAD, sea rule at optimizeAndCompile HEAD
  mixin/RandomStateMixin        compiler access and sky layout storage
  mixin/NoiseBasedChunkGeneratorMixin  keeps carvers out of sky islands (applyCarvingMask filter, require 0)
  mixin/PlayerSpawnFinderMixin  rejects spawn columns whose top is a sky island (require 0)
  mixin/client/WorldCreationUiStateMixin  "Customize" button for noise based world types (require 0)
common/src/main/resources/
  brand_new_world.mixins.json, assets/brand_new_world/lang/en_us.json and pt_br.json
  data/legacy_islands/worldgen/noise_settings/overworld.json   kept for worlds of the former Legacy Islands world type
fabric/     entry point, built-in pack (ModPackSource + PackRepositoryMixin), Mod Menu integration
neoforge/   entry point, config screen registration, META-INF/neoforge.mods.toml
```

## How it fits together

1. `ChunkMapMixin` passes each new dimension's `RandomState` to `WorldSetup.install`.
2. `WorldSetup` only acts on noise based generators, in the overworld (or any dimension using the
   former `legacy_islands:overworld` noise settings, which always get ocean islands). Settings:
   `<world>/brand_new_world.json` if present; else `<world>/legacy_islands.json` (a Legacy Islands
   world: read with its rules, sky islands take the default, on); else, when the dimension has no
   saved chunks, the global config is copied into the world; else (existing world made without the
   mod) nothing is installed.
3. Ocean islands: `IslandRewriteRule(IslandLayout(seed, settings), router)` set as the sea rule. It
   rewrites the whole tree right before compilation, wrapping the climate noises.
4. Sky islands: `SkyInstall` finds the cave-free terrain (`sloped_cheese`), builds the island world
   versions of terrain and climate (`IslandWorldRewrite.of`, wrapped in `IslandWorldFunction`, which
   only Minecraft's own rules can enter, so the sea rule never reshapes the sky islands), creates
   `SkyLayout(seed, settings, randomState::getSampler, ...)` and sets `SkyRewriteRule` as the sky rule.
   The rule swaps the router's final density for `max(vanilla, interpolated sky terrain + beardifier)`
   and each biome parameter for `SkyClimateFunction`, which inside an island returns the island
   world's value at the island's offset (depth fixed at 0), so islands can hold several biomes.
5. Order matters and must be kept: sky rule at `getSampler`, then sea rule at `optimizeAndCompile`.
   The sky layout measures the ground through `getSampler`, so islands keep clear of the ocean
   islands below.

Sky options map onto `SkyLayout`: `skySpacingChunks` is the cell width, `skyIslandChance` the main
island chance, `skySmallIslands` the most small islands per cell (keeps the random call order of
Sky Archipelago at 3), `skyIslandSize` scales radii and underside caps, `skyMinHeight` and
`skyMaxHeight` the top target range (islands lifted more than 11 blocks above the maximum are left
out), `skyGroundClearance` the free space above the ground.

Performance notes (1.0.1): in 26.3 Minecraft calls `getSampler` on every request (per chunk, and
per column in some places) and samples biome parameters point by point at every quart, so the same
column is looked up hundreds of times. `IslandLayout.spotAt` and `SkyLayout.spotAt`/`spotNear`
(biome margin) go through `SpotCache`; that removed most of the overhead (both kinds of islands:
about +10 to 15 percent per chunk over vanilla in a single thread, down from +60 to 100 percent).
What is left is mostly vanilla noise sampled for the island terrain. Hashing the replacement
functions in the compiler map and the equality checks of the sky rule cost under 1 percent.
Optional hooks use `require = 0`, so a mod that replaces those methods disables that hook instead
of crashing the game; the core hooks keep the default `require = 1`.

The settings screen marks a range whose minimum is above its maximum (islets, sky heights) in red
and disables Done, instead of letting `sanitize()` change it silently. Every option also needs a
`pt_br` translation.

Global config: `config/brand_new_world.json`; world copy: `<world>/brand_new_world.json`. Missing
fields take their defaults, except `coastShape`, which reads 0 in world files (Legacy Islands worlds
from before natural coasts). Every option needs a `brand_new_world.config.<key>` label and `.tooltip`.

## Verifying changes

Verified offline with throwaway Java programs (kept out of the repository) against the Minecraft
jar and the built classes: `VanillaRegistries.createWorldLookup()`, a `RandomState` for the overworld,
the rules chained like the hooks (`rs.getSampler(sea.rewrite(sky.rewrite(f)))`, cached per function).
Checks used for 1.0.0:

- Equivalence: final density of whole chunks and all six biome parameters over a 2,048 block square
  equal Legacy Islands 1.6.0 + Sky Archipelago 1.1.0 exactly (classes of both loaded side by side,
  built with reflection), and likewise for ocean only, sky only and both off (vanilla).
- The same comparison also samples every biome parameter point by point at every quart (the path
  the biome sampler uses and the column caches speed up).
- Sky island quality, with defaults and extreme sky settings: ground unchanged outside and below
  the sky islands, island tops within range, clearance kept, no caves, biomes on islands always
  from the island world (no ground biome at the edges), point and volume sampling agree.

- Performance: a benchmark that runs the generation work of real chunks through the hooks
  (biomes at every quart, final density over the chunk, surface level per column) and JFR
  profiles (`jdk.ExecutionSample`), in one thread and in eight.
- Spawn: with sky islands over vanilla ground, about 2 percent of worlds had a sky island over the
  spawn column found by `NoiseSpawnFinder`; the spawn search area always has open columns.

Run checks with `nice -n 10` and `-XX:ActiveProcessorCount=<half the cores>`, and build with
`--max-workers=<half the cores>`. Nothing has been tested in game yet, including the settings screen.

## Releasing

When the owner asks for a release: `nice -n 10 ./gradlew clean build`, then
`gh release create v<version> <fabric jar> <neoforge jar> --title "Brand New World <version> for Minecraft 26.3" --notes-file <notes> --target main`.
Release notes are in English, without emojis or attribution, list the changes and both jars, and
say what happens to existing worlds. Check that the tag points at the right commit and both jars
are attached.
