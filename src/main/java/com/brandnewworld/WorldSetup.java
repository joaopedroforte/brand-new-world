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
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;

/**
 * Connects a world to the island generators.
 *
 * <p>When a dimension's chunk map is created, it first decides here whether the dimension gets
 * islands, then creates its RandomState. While the RandomState wires up its noise router, the plan
 * rewrites the router, so every part of world generation (terrain, biomes, aquifers, structures,
 * the spawn search) sees the same islands from the very first chunk.
 */
public final class WorldSetup {
	/** Name of the file inside the world folder that stores the settings the world was created with. */
	private static final String WORLD_SETTINGS_FILE = "brand_new_world.json";

	/** The plan of the RandomState being created on this thread, if any. */
	private static final ThreadLocal<Plan> PENDING = new ThreadLocal<>();

	private WorldSetup() {
	}

	/** What one dimension gets. Applied to the router of its RandomState while it is created. */
	public record Plan(WorldSettings settings, long seed, ServerLevel level) {
		/**
		 * Rewrites the router before Minecraft wires it.
		 *
		 * @param wire wires a function the way the RandomState wires its router (noise instances)
		 */
		public NoiseRouter apply(NoiseRouter router, RandomState randomState, UnaryOperator<DensityFunction> wire) {
			IslandRewriteRule sea = null;
			if (settings.seaIslands) {
				sea = new IslandRewriteRule(new IslandLayout(seed, settings), router);
				BrandNewWorld.LOGGER.info("Ocean islands enabled for this world");
			}
			NoiseRouter result = router;
			if (settings.skyIslands) {
				NoiseRouter withSky = SkyInstall.install(randomState, router, level, settings, seed, sea, wire);
				if (withSky != null) {
					result = withSky;
					BrandNewWorld.LOGGER.info("Sky islands enabled for the overworld");
				}
			}
			// The sea rule runs last over the whole router, so the ground below the sky islands becomes
			// ocean islands too. The sky islands are held in a node the rule cannot enter.
			return sea == null ? result : sea.rewrite(result);
		}
	}

	/** The plan for the RandomState that is being created on this thread, or null. */
	public static @Nullable Plan pending() {
		return PENDING.get();
	}

	/** Creates a RandomState with a plan for it, or plainly when the plan is null. */
	public static <T> T withPlan(@Nullable Plan plan, Supplier<T> create) {
		if (plan == null) {
			return create.get();
		}
		PENDING.set(plan);
		try {
			return create.get();
		} finally {
			PENDING.remove();
		}
	}

	/** Decides what a dimension gets, or null when it stays vanilla. */
	public static @Nullable Plan prepare(ChunkGenerator generator, ServerLevel level, LevelStorageSource.LevelStorageAccess storage, long seed) {
		// Only noise based overworld terrain can get islands. Flat, debug and custom generators from
		// other mods are left alone.
		if (!(generator instanceof NoiseBasedChunkGenerator) || !level.dimension().equals(Level.OVERWORLD)) {
			return null;
		}
		WorldSettings settings = loadWorldSettings(storage, level);
		if (settings == null) {
			// The world already has terrain that was made without the mod. Adding islands now would cut
			// through it, so it keeps generating as before.
			BrandNewWorld.LOGGER.info("Existing world created without Brand New World, island generation stays off");
			return null;
		}
		if (!settings.seaIslands && !settings.skyIslands) {
			return null;
		}
		return new Plan(settings, seed, level);
	}

	/**
	 * The settings of a world, or null when it already has terrain made without the mod.
	 *
	 * <p>New worlds copy the global config into their own folder. Existing worlds always reuse their
	 * stored copy, so changing the config later never creates seams in worlds that already exist.
	 */
	private static @Nullable WorldSettings loadWorldSettings(LevelStorageSource.LevelStorageAccess storage, ServerLevel level) {
		Path file = storage.getLevelPath(LevelResource.ROOT).resolve(WORLD_SETTINGS_FILE);
		if (Files.isRegularFile(file)) {
			return WorldSettings.read(file, false);
		}
		if (hasSavedChunks(storage.getDimensionPath(level.dimension()))) {
			return null;
		}
		WorldSettings settings = BrandNewWorldConfig.get();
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
