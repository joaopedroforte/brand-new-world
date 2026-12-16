package com.brandnewworld.sky;

import com.brandnewworld.BrandNewWorld;
import com.brandnewworld.WorldCompiler;
import com.brandnewworld.WorldRandomState;
import com.brandnewworld.config.WorldSettings;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import org.jspecify.annotations.Nullable;

/**
 * Adds the sky islands to a dimension. Called by {@link com.brandnewworld.WorldSetup} once per
 * dimension, before anything is generated.
 */
public final class SkyInstall {
	/** Vanilla terrain without caves. Every overworld variant names it like this. */
	private static final String SLOPED_CHEESE = "sloped_cheese";
	private static final ResourceKey<DensityFunction> VANILLA_SLOPED_CHEESE =
		ResourceKey.create(Registries.DENSITY_FUNCTION, Identifier.withDefaultNamespace("overworld/sloped_cheese"));

	private SkyInstall() {
	}

	/** Returns false when the dimension's terrain has no cave-free part the islands can be made of. */
	public static boolean install(RandomState randomState, NoiseBasedChunkGenerator generator, ServerLevel level, WorldSettings settings, long seed) {
		NoiseRouter router = generator.generatorSettings().value().noiseRouter();
		DensityFunction terrain = findTerrain(router.finalDensity(), level);
		if (terrain == null) {
			BrandNewWorld.LOGGER.warn("No cave-free overworld terrain found, sky islands are disabled for this world");
			return false;
		}

		DensityFunction[] parameters = SkyRewriteRule.parameters(router);
		DensityFunction[] islandClimate = new DensityFunction[parameters.length];
		for (int i = 0; i < parameters.length; i++) {
			islandClimate[i] = i == SkyLayout.DEPTH ? null : IslandWorldRewrite.of(parameters[i]);
		}
		DensityFunction islandTerrain = IslandWorldRewrite.of(terrain);
		// The layout measures the ground through the dimension's own compiler, so it sees the ocean
		// islands too when they are on.
		SkyLayout layout = new SkyLayout(seed, settings, randomState::getSampler, terrain, islandTerrain);

		// Every function this world compiles from now on goes through the rule. Nothing has been
		// compiled yet, so terrain, biomes, structures and the spawn search all see the same islands.
		WorldRandomState state = (WorldRandomState) (Object) randomState;
		state.brandNewWorld$setSkyLayout(layout);
		((WorldCompiler) state.brandNewWorld$compiler()).brandNewWorld$setSkyRule(new SkyRewriteRule(router, islandTerrain, islandClimate, layout));
		return true;
	}

	/**
	 * Finds the vanilla terrain without caves ("sloped cheese") used by the final density, which is
	 * where vanilla, large biomes, amplified and most terrain datapacks keep it. Falls back to the
	 * vanilla definition from the registry.
	 */
	private static @Nullable DensityFunction findTerrain(DensityFunction finalDensity, ServerLevel level) {
		DensityFunction found = search(finalDensity, Collections.newSetFromMap(new IdentityHashMap<>()));
		if (found != null) {
			return found;
		}
		return level.registryAccess().lookupOrThrow(Registries.DENSITY_FUNCTION).get(VANILLA_SLOPED_CHEESE)
			.<DensityFunction>map(DensityFunctions.HolderHolder::new)
			.orElse(null);
	}

	private static @Nullable DensityFunction search(DensityFunction function, Set<DensityFunction> visited) {
		if (!visited.add(function)) {
			return null;
		}
		if (function instanceof DensityFunctions.HolderHolder(Holder<DensityFunction> holder)) {
			if (holder.unwrapKey().map(key -> key.identifier().getPath().endsWith(SLOPED_CHEESE)).orElse(false)) {
				return function;
			}
			return search(holder.value(), visited);
		}
		DensityFunction[] result = new DensityFunction[1];
		// rewriteChildren is the only way to reach the children of any function; nothing is changed.
		function.rewriteChildren(new DfRewriteRule() {
			@Override
			public DensityFunction rewrite(DensityFunction child) {
				if (result[0] == null) {
					result[0] = search(child, visited);
				}
				return child;
			}
		});
		return result[0];
	}
}
