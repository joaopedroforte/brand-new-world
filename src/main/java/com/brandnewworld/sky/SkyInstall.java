package com.brandnewworld.sky;

import com.brandnewworld.BrandNewWorld;
import com.brandnewworld.WorldRandomState;
import com.brandnewworld.config.WorldSettings;
import com.brandnewworld.sea.IslandRewriteRule;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Adds the sky islands to a dimension. Called by {@link com.brandnewworld.WorldSetup} once per
 * dimension, while its RandomState is created and before anything is generated.
 */
public final class SkyInstall {
	/** Vanilla terrain without caves. Every overworld variant names it like this. */
	private static final String SLOPED_CHEESE = "sloped_cheese";
	private static final ResourceKey<DensityFunction> VANILLA_SLOPED_CHEESE =
		ResourceKey.create(Registries.DENSITY_FUNCTION, ResourceLocation.withDefaultNamespace("overworld/sloped_cheese"));

	/** Rebuilds a tree without changing it, so two trees can be compared. */
	private static final DensityFunction.Visitor SAME = function -> function;

	private SkyInstall() {
	}

	/**
	 * The router with the sky islands added, or null when the dimension's terrain has no cave-free
	 * part the islands can be made of.
	 *
	 * @param sea  the ocean island rule of the dimension, or null; the islands keep clear of its ground
	 * @param wire wires a function to the dimension's noises
	 */
	public static @Nullable NoiseRouter install(RandomState randomState, NoiseRouter router, ServerLevel level, WorldSettings settings,
		long seed, @Nullable IslandRewriteRule sea, UnaryOperator<DensityFunction> wire) {
		DensityFunction terrain = findTerrain(router.finalDensity(), level);
		if (terrain == null) {
			BrandNewWorld.LOGGER.warn("No cave-free overworld terrain found, sky islands are disabled for this world");
			return null;
		}

		DensityFunction[] parameters = SkyRewriteRule.parameters(router);
		DensityFunction[] islandClimate = new DensityFunction[parameters.length];
		for (int i = 0; i < parameters.length; i++) {
			islandClimate[i] = i == SkyLayout.DEPTH ? null : IslandWorldRewrite.of(parameters[i]);
		}
		DensityFunction islandTerrain = IslandWorldRewrite.of(terrain);
		// The layout measures the ground as the dimension generates it, so it sees the ocean islands
		// too when they are on.
		DensityFunction groundTerrain = sea == null ? terrain : sea.rewrite(terrain);
		SkyLayout layout = new SkyLayout(seed, settings, wire.apply(groundTerrain), wire.apply(islandTerrain));

		((WorldRandomState) (Object) randomState).brandNewWorld$setSkyLayout(layout);
		return SkyRewriteRule.apply(router, islandTerrain, islandClimate, layout);
	}

	/**
	 * Finds the vanilla terrain without caves ("sloped cheese") used by the final density, which is
	 * where vanilla, large biomes, amplified and most terrain datapacks keep it. Falls back to the
	 * vanilla definition from the registry.
	 */
	private static @Nullable DensityFunction findTerrain(DensityFunction finalDensity, ServerLevel level) {
		Registry<DensityFunction> registry = level.registryAccess().registryOrThrow(Registries.DENSITY_FUNCTION);
		// References lose their name when a tree is walked, so the candidates are compared by content.
		List<DensityFunction> candidates = new ArrayList<>();
		for (Map.Entry<ResourceKey<DensityFunction>, DensityFunction> entry : registry.entrySet()) {
			if (entry.getKey().location().getPath().endsWith(SLOPED_CHEESE)) {
				candidates.add(entry.getValue().mapAll(SAME));
			}
		}
		DensityFunction[] found = new DensityFunction[1];
		finalDensity.mapAll(function -> {
			if (found[0] == null && function instanceof DensityFunctions.HolderHolder holder && candidates.contains(holder.function().value())) {
				found[0] = function;
			}
			return function;
		});
		if (found[0] != null) {
			return found[0];
		}
		DensityFunction vanilla = registry.get(VANILLA_SLOPED_CHEESE);
		return vanilla == null ? null : vanilla.mapAll(SAME);
	}
}
