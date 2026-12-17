package com.brandnewworld.sky;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;

/**
 * Replaces the top level functions of the overworld noise router: the final density gets the sky
 * islands added on top of the vanilla terrain, and the biome parameters take each island's own
 * values inside the islands. Every other function (aquifers, surface level, ore veins, functions
 * added by other mods) is kept unchanged.
 */
final class SkyRewriteRule {
	private SkyRewriteRule() {
	}

	static NoiseRouter apply(NoiseRouter router, DensityFunction islandTerrain, DensityFunction[] islandClimate, SkyLayout layout) {
		// Islands are interpolated on the same cells as vanilla terrain and merged with it. Minecraft
		// adds the beardifier on top of the final density, so structures placed on an island still get
		// their terrain adaptation.
		DensityFunction finalDensity = DensityFunctions.max(router.finalDensity(),
			DensityFunctions.interpolated(new SkyTerrainFunction(islandTerrain, layout)));
		DensityFunction[] climate = parameters(router);
		for (int i = 0; i < climate.length; i++) {
			climate[i] = new SkyClimateFunction(climate[i], islandClimate[i], layout);
		}
		return new NoiseRouter(
			router.barrierNoise(),
			router.fluidLevelFloodednessNoise(),
			router.fluidLevelSpreadNoise(),
			router.lavaNoise(),
			climate[SkyLayout.TEMPERATURE],
			climate[SkyLayout.VEGETATION],
			climate[SkyLayout.CONTINENTS],
			climate[SkyLayout.EROSION],
			climate[SkyLayout.DEPTH],
			climate[SkyLayout.RIDGES],
			router.initialDensityWithoutJaggedness(),
			finalDensity,
			router.veinToggle(),
			router.veinRidged(),
			router.veinGap()
		);
	}

	/** The biome parameters of a router, in {@link SkyLayout} parameter order. */
	static DensityFunction[] parameters(NoiseRouter router) {
		return new DensityFunction[] {router.temperature(), router.vegetation(), router.continents(), router.erosion(), router.depth(), router.ridges()};
	}
}
