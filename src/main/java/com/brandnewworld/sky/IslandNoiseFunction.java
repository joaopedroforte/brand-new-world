package com.brandnewworld.sky;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Tames one of the vanilla terrain noises for the island world: islands are always land, never
 * ocean, beach or river, and never tall enough to leave the sky.
 *
 * <p>Created at runtime only and never saved, so it has no codec.
 */
public record IslandNoiseFunction(DensityFunction input, Mode mode) implements DensityFunction {
	public enum Mode {
		/** Continentalness: always inland, from near the coast to far inland. */
		CONTINENTS,
		/** Erosion: no peaks. */
		EROSION,
		/** Ridges (weirdness): no river valleys, the sign (biome variants) is kept. */
		RIDGES
	}

	static double apply(Mode mode, double value) {
		return switch (mode) {
			case CONTINENTS -> remap(value, -1.0, 1.0, -0.05, 0.55);
			case EROSION -> remap(value, -1.0, 1.0, -0.55, 1.0);
			case RIDGES -> Math.copySign(0.08 + 0.92 * Math.min(1.0, Math.abs(value)), value);
		};
	}

	@Override
	public double compute(FunctionContext context) {
		return apply(mode, input.compute(context));
	}

	@Override
	public void fillArray(double[] values, ContextProvider provider) {
		input.fillArray(values, provider);
		for (int i = 0; i < values.length; i++) {
			values[i] = apply(mode, values[i]);
		}
	}

	@Override
	public DensityFunction mapAll(Visitor visitor) {
		return visitor.apply(new IslandNoiseFunction(input.mapAll(visitor), mode));
	}

	@Override
	public double minValue() {
		return switch (mode) {
			case CONTINENTS -> -0.05;
			case EROSION -> -0.55;
			case RIDGES -> -1.0;
		};
	}

	@Override
	public double maxValue() {
		return switch (mode) {
			case CONTINENTS -> 0.55;
			case EROSION, RIDGES -> 1.0;
		};
	}

	@Override
	public KeyDispatchDataCodec<? extends DensityFunction> codec() {
		throw new UnsupportedOperationException("Brand New World density functions are created at runtime and are never encoded");
	}

	private static double remap(double value, double fromMin, double fromMax, double toMin, double toMax) {
		double t = Math.max(0.0, Math.min(1.0, (value - fromMin) / (fromMax - fromMin)));
		return toMin + (toMax - toMin) * t;
	}
}
