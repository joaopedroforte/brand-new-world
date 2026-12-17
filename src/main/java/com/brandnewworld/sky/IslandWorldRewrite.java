package com.brandnewworld.sky;

import com.brandnewworld.sea.IslandRewriteRule;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * Builds the "island world" version of a density function: the same function with the vanilla
 * continentalness, erosion and ridge noises tamed by {@link IslandNoiseFunction}. Every other part
 * (including changes made by other mods or datapacks) is kept exactly as it is.
 */
final class IslandWorldRewrite implements DensityFunction.Visitor {
	/** The island world version of a function, kept out of reach of other mods' rewrites. */
	static DensityFunction of(DensityFunction function) {
		return new IslandWorldFunction(function.mapAll(new IslandWorldRewrite()));
	}

	/** Called for every node, children first. */
	@Override
	public DensityFunction apply(DensityFunction function) {
		if (function instanceof IslandNoiseFunction) {
			return function;
		}
		DensityFunction.NoiseHolder noise = IslandRewriteRule.noiseOf(function);
		if (noise == null) {
			return function;
		}
		IslandNoiseFunction.Mode mode = modeOf(noise.noiseData());
		return mode == null ? function : new IslandNoiseFunction(function, mode);
	}

	private static @Nullable IslandNoiseFunction.Mode modeOf(Holder<NormalNoise.NoiseParameters> noise) {
		if (noise.is(Noises.CONTINENTALNESS) || noise.is(Noises.CONTINENTALNESS_LARGE)) {
			return IslandNoiseFunction.Mode.CONTINENTS;
		}
		if (noise.is(Noises.EROSION) || noise.is(Noises.EROSION_LARGE)) {
			return IslandNoiseFunction.Mode.EROSION;
		}
		if (noise.is(Noises.RIDGE)) {
			return IslandNoiseFunction.Mode.RIDGES;
		}
		return null;
	}
}
