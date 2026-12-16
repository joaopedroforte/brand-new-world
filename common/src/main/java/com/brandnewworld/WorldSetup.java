package com.brandnewworld;

import com.brandnewworld.config.BrandNewWorldConfig;
import com.brandnewworld.config.WorldSettings;
import com.brandnewworld.sea.IslandLayout;
import com.brandnewworld.sea.IslandRewriteRule;
import com.brandnewworld.sky.SkyInstall;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.jspecify.annotations.Nullable;

/**
 * Connects a world to the island generators. Called once per dimension when its chunk map is
 * created, before anything is generated.
 */
public final class WorldSetup {
	/** Name of the file inside the world folder that stores the settings the world was created with. */
	private static final String WORLD_SETTINGS_FILE = "brand_new_world.json";
	/** Settings file of worlds created with Legacy Islands, read when a world has no file of its own. */
	private static final String LEGACY_SETTINGS_FILE = "legacy_islands.json";

	private WorldSetup() {
	}

	public static void install(RandomState randomState, ChunkGenerator generator, ServerLevel level,
		LevelStorageSource.LevelStorageAccess storage, long seed) {
		// Only noise based terrain can get islands. Flat, debug and custom generators from other mods
		// are left alone.
		if (!(generator instanceof NoiseBasedChunkGenerator noiseGenerator)) {
			return;
		}
		// Worlds made with the old Legacy Islands world type are recognised by their noise settings.
		boolean legacyWorldType = noiseGenerator.generatorSettings().is(BrandNewWorld.LEGACY_ISLAND_NOISE_SETTINGS);
		boolean overworld = level.dimension().equals(Level.OVERWORLD);
		if (!legacyWorldType && !overworld) {
			return;
		}

		WorldSettings settings = loadWorldSettings(storage, level, legacyWorldType);
		if (settings == null) {
			// The world already has terrain that was made without the mod. Adding islands now would cut
			// through it, so it keeps generating as before.
			BrandNewWorld.LOGGER.info("Existing world created without Brand New World, island generation stays off");
			return;
		}

		if (settings.seaIslands || legacyWorldType) {
			// Every density function this world compiles from now on goes through the island rewrite.
			// Nothing has been compiled yet at this point, so terrain, biomes, aquifers and the spawn
			// search all see the same islands.
			IslandLayout layout = new IslandLayout(seed, settings);
			WorldCompiler compiler = (WorldCompiler) ((WorldRandomState) (Object) randomState).brandNewWorld$compiler();
			compiler.brandNewWorld$setSeaRule(new IslandRewriteRule(layout, noiseGenerator.generatorSettings().value().noiseRouter()));
			BrandNewWorld.LOGGER.info("Ocean islands enabled for this world");
		}
		if (settings.skyIslands && overworld && SkyInstall.install(randomState, noiseGenerator, level, settings, seed)) {
			BrandNewWorld.LOGGER.info("Sky islands enabled for the overworld");
		}
	}

	/**
	 * The settings of a world, or null when it already has terrain made without the mod.
	 *
	 * <p>New worlds copy the global config into their own folder. Existing worlds always reuse their
	 * stored copy, so changing the config later never creates seams in worlds that already exist.
	 * Worlds made with Legacy Islands keep their ocean islands, read from that mod's file or, for the
	 * former world type, from the global config as that mod did.
	 */
	private static @Nullable WorldSettings loadWorldSettings(LevelStorageSource.LevelStorageAccess storage, ServerLevel level, boolean legacyWorldType) {
		Path root = storage.getLevelPath(LevelResource.ROOT);
		Path file = root.resolve(WORLD_SETTINGS_FILE);
		if (Files.isRegularFile(file)) {
			return WorldSettings.read(file, false);
		}
		Path legacy = root.resolve(LEGACY_SETTINGS_FILE);
		WorldSettings settings;
		if (Files.isRegularFile(legacy)) {
			settings = WorldSettings.read(legacy, false);
		} else if (!legacyWorldType && hasSavedChunks(storage.getDimensionPath(level.dimension()))) {
			return null;
		} else {
			settings = BrandNewWorldConfig.get();
		}
		settings.write(file);
		return settings;
	}

	/** True when the dimension already stores generated chunks. */
	private static boolean hasSavedChunks(Path dimension) {
		Path regions = dimension.resolve("region");
		if (!Files.isDirectory(regions)) {
			return false;
		}
		try (DirectoryStream<Path> files = Files.newDirectoryStream(regions, "*.mca")) {
			for (Path region : files) {
				if (Files.size(region) > 0) {
					return true;
				}
			}
		} catch (IOException e) {
			// When in doubt, protect the existing world.
			BrandNewWorld.LOGGER.warn("Could not read {}", regions, e);
			return true;
		}
		return false;
	}
}
