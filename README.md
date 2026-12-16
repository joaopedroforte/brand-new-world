# Brand New World

Brand New World turns the overworld into an endless ocean scattered with independent islands, and fills the sky above it with floating islands of vanilla terrain. It combines two mods, [Legacy Islands](https://github.com/joaopedroforte/legacy-islands) and [Sky Archipelago](https://github.com/joaopedroforte/sky-archipelago), into one, with a single settings screen to choose which kinds of islands a world gets.

## Features

### Ocean islands

- **An ocean world.** The ground becomes a sea of separate islands, scattered at random. Most islands are compact; others stretch into longer or bent shapes. Islands never touch each other, and the next one is usually a short trip across open water.
- **Natural coastlines.** Islands have irregular outlines with rounded corners, headlands, coves and small rocks, instead of straight edges.
- **Islets.** Small islets are scattered through the open sea between the main islands.
- **Every island is unique.** Biomes are rolled independently for each island, so neighbouring islands can look and feel completely different.
- **One continuous sea.** The ocean between the islands flows naturally from one region to the next, with no visible borders.
- **A fair start.** Players always begin on land, on the island at the centre of the world.

### Sky islands

- **Islands in layers.** Floating islands hang at many different heights in the upper sky, never all on one level. Large islands are often surrounded by a few smaller ones.
- **Vanilla terrain in the sky.** The top of every island is real vanilla terrain, with its hills, trees, grass, sand or snow.
- **Biomes of their own.** Each island takes its biomes from its own piece of the world, so it can look completely different from its neighbours and from the ground below. Larger islands can hold several biomes, with natural borders between them.
- **Natural shapes.** Irregular outlines, rounded edges and a rocky underside that tapers down into hanging rocks.
- **Solid islands.** Sky islands have no caves, and always keep clear of the ground below, ocean islands included.

### Everywhere

- **Your choice of islands.** Ocean islands and sky islands are both on by default. Either one can be turned off, for a vanilla ground under the sky islands or an empty sky over the ocean.
- **Configurable.** Island sizes and shapes, coasts, islets, the amount of land, and the spacing, size and height of the sky islands can all be changed from an in-game settings screen or from the config file.
- **Vanilla content intact.** All vanilla biomes and structures keep generating, on the ground and on the sky islands. The Nether and the End are not changed.
- **Every new world.** All newly created worlds get islands, whatever world type is picked, as long as it uses regular terrain (superflat and debug worlds stay as they are). Worlds that already existed before the mod was installed keep generating as before.
- **Mod friendly.** Biomes and structures added by other mods or datapacks keep working, and so do world types and terrain datapacks that build on the regular overworld terrain.
- **Server-side.** Only the server, or the host in singleplayer, needs the mod installed. Players joining do not need it.
- **Lightweight.** No dependencies and no extra libraries. Built to keep world generation fast.

## Usage

### Singleplayer

Create a new world as usual; it gets ocean islands and sky islands. Use the **Customize** button next to the world type on the **World** tab to choose the kinds of islands and adjust their settings before the world is created.

### Dedicated server

Install the mod on the server before the world is generated. Settings for new worlds are read from `config/brand_new_world.json`.

### Settings

The settings screen is available from:

- the **Customize** button on the world creation screen,
- **Mod Menu** on Fabric (optional, not required to run the mod),
- the **Mods** list on NeoForge.

The settings are grouped into:

- **Generation:** ocean islands and sky islands on or off.
- **Ocean Islands**, **Ocean Island Shapes**, **Islets** and **Ocean:** the options of Legacy Islands.
- **Sky Islands:** how far apart the groups of islands are, how often large islands appear, how many small islands surround them, their size, the range of heights they float at and how much room they keep above the ground.

A world remembers the settings it was created with, in `brand_new_world.json` inside the world folder, so changing them later only affects new worlds.

### Coming from Legacy Islands or Sky Archipelago

Brand New World replaces both mods; remove them before installing it. With the default settings it generates exactly the same terrain as the two mods together, so worlds keep generating without seams:

- Worlds created with Legacy Islands keep their ocean island settings and also get sky islands, as they did when Sky Archipelago was installed. To keep the sky empty in such a world, set `skyIslands` to `false` in its `brand_new_world.json` before loading it.
- Other worlds that were already generated keep generating without islands. Sky Archipelago left no file in the world folder, so a world made with Sky Archipelago alone needs one to keep its sky islands: put a `brand_new_world.json` containing `{"seaIslands": false}` in the world folder before loading it.

## Supported versions

| Loader   | Minecraft |
|----------|-----------|
| Fabric   | 26.3      |
| NeoForge | 26.3      |

The Fabric version does not need Fabric API.

## Building

Requires Java 25.

```
./gradlew build
```

The finished jars are placed in `fabric/build/libs` and `neoforge/build/libs`.

## Development

The code of this mod was written with the assistance of a large language model (LLM), under the direction and review of the author.

## License

Released under the MIT License. See [LICENSE](LICENSE).
