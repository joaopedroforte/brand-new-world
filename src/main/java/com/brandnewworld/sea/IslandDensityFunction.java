package com.brandnewworld.sea;

import com.brandnewworld.ShiftedContext;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Wraps one of the vanilla climate or terrain noises. On an island the noise is sampled with the
 * island's own offset; in the water it is sampled without any offset, so the sea is one continuous
 * vanilla ocean. Terrain noises are blended between the two near the coast.
 *
 * <p>Instances are created at runtime by {@link IslandRewriteRule} and are never saved to disk,
 * so this function has no codec.
 */
public record IslandDensityFunction(DensityFunction input, IslandLayout layout, Mode mode) implements DensityFunction {
	public enum Mode {
		/** Continentalness: reshaped so land only exists on islands. */
		CONTINENTS,
		/** Temperature and humidity: island value on land, shared sea value in the water. */
		CLIMATE,
		/** Erosion: island value on land, fading into the sea value under the water. */
		EROSION,
		/** Ridges: island value on land, fading into the sea value under the water. */
		RIDGES
	}

	@Override
	public double compute(FunctionContext context) {
		int x = context.blockX();
		int z = context.blockZ();
		IslandLayout.Spot spot = layout.spotAt(x, z);
		float island = 0.0F;
		float sea = 0.0F;
		if (layout.usesIsland(spot, mode == Mode.EROSION || mode == Mode.RIDGES)) {
			island = (float) input.compute(new ShiftedContext(context, x + spot.owner().shiftX(), context.blockY(), z + spot.owner().shiftZ()));
		}
		if (layout.usesSea(spot)) {
			sea = (float) input.compute(context);
		}
		return switch (mode) {
			case CONTINENTS -> layout.continentalness(spot, island, sea);
			case CLIMATE -> layout.climate(spot, island, sea);
			case EROSION -> layout.erosion(spot, island, sea);
			case RIDGES -> layout.ridges(spot, island, sea);
		};
	}

	@Override
	public void fillArray(double[] values, ContextProvider provider) {
		provider.fillAllDirectly(values, this);
	}

	@Override
	public DensityFunction mapAll(Visitor visitor) {
		return visitor.apply(new IslandDensityFunction(input.mapAll(visitor), layout, mode));
	}

	@Override
	public double minValue() {
		// A pick or blend of two values of the same noise stays within that noise's range. Mushroom
		// fields keep the low end of the vanilla noise, land never goes above LAND_MAX.
		return mode == Mode.CONTINENTS ? Math.min(input.minValue(), IslandLayout.SEA_MIN) : input.minValue();
	}

	@Override
	public double maxValue() {
		return mode == Mode.CONTINENTS ? IslandLayout.LAND_MAX : input.maxValue();
	}

	@Override
	public KeyDispatchDataCodec<? extends DensityFunction> codec() {
		throw new UnsupportedOperationException("Brand New World density functions are created at runtime and are never encoded");
	}
}
