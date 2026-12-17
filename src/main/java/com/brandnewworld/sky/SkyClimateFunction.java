package com.brandnewworld.sky;

import com.brandnewworld.ShiftedContext;
import javax.annotation.Nullable;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Wraps one of the biome parameters of the noise router. Inside an island (from just under its
 * underside up to the sky) the parameter is read from the island's own world at the same place its
 * terrain comes from, so the biomes on an island follow its terrain exactly as they would in vanilla,
 * and a large island can hold several biomes. Everywhere else the vanilla value is used unchanged.
 *
 * <p>Created at runtime only and never saved, so it has no codec.
 *
 * @param island the parameter in the island world, or null for depth, which is fixed at the surface
 */
public record SkyClimateFunction(DensityFunction input, @Nullable DensityFunction island, SkyLayout layout) implements DensityFunction {
	@Override
	public double compute(FunctionContext context) {
		int x = context.blockX();
		int z = context.blockZ();
		SkyLayout.Spot spot = layout.spotNear(x, z, SkyLayout.BIOME_MARGIN);
		if (spot != null && covers(spot, context.blockY())) {
			// Climate noises do not change with height.
			return island == null ? 0.0 : island.compute(new ShiftedContext(context, x + spot.island().shiftX, 0, z + spot.island().shiftZ));
		}
		return input.compute(context);
	}

	private static boolean covers(SkyLayout.Spot spot, int y) {
		return y >= spot.placement().bottomMin() - 8;
	}

	@Override
	public void fillArray(double[] values, ContextProvider provider) {
		provider.fillAllDirectly(values, this);
	}

	@Override
	public DensityFunction mapAll(Visitor visitor) {
		return visitor.apply(new SkyClimateFunction(input.mapAll(visitor), island == null ? null : island.mapAll(visitor), layout));
	}

	@Override
	public double minValue() {
		return Math.min(input.minValue(), island == null ? 0.0 : island.minValue());
	}

	@Override
	public double maxValue() {
		return Math.max(input.maxValue(), island == null ? 0.0 : island.maxValue());
	}

	@Override
	public KeyDispatchDataCodec<? extends DensityFunction> codec() {
		throw new UnsupportedOperationException("Brand New World density functions are created at runtime and are never encoded");
	}
}
