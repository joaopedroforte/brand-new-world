package com.brandnewworld.sky;

import com.brandnewworld.ShiftedContext;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density of the sky islands. Inside an island the vanilla terrain (without caves) of the island's own
 * world is sampled, moved up into the sky, and shaped by the island outline and underside. Everywhere
 * else the result is a constant negative value, so the rest of the world is left to vanilla.
 *
 * <p>Created at runtime only and never saved, so it has no codec.
 */
public record SkyTerrainFunction(DensityFunction input, SkyLayout layout) implements DensityFunction {
	/** Density outside the islands: always air, and always lower than the vanilla density. */
	static final double OUTSIDE = -1.0;

	@Override
	public double compute(FunctionContext context) {
		int x = context.blockX();
		int y = context.blockY();
		int z = context.blockZ();
		SkyLayout.Spot spot = layout.spotAt(x, z);
		if (spot == null || !spot.placement().holds(y)) {
			return OUTSIDE;
		}
		SkyIsland island = spot.island();
		double top = input.compute(new ShiftedContext(context, x + island.shiftX, y - spot.placement().shiftY(), z + island.shiftZ));
		return layout.density(spot, x, y, z, top);
	}

	@Override
	public void fillArray(double[] values, ContextProvider provider) {
		provider.fillAllDirectly(values, this);
	}

	@Override
	public DensityFunction mapAll(Visitor visitor) {
		return visitor.apply(new SkyTerrainFunction(input.mapAll(visitor), layout));
	}

	@Override
	public double minValue() {
		return OUTSIDE;
	}

	@Override
	public double maxValue() {
		return 1.5;
	}

	@Override
	public KeyDispatchDataCodec<? extends DensityFunction> codec() {
		throw new UnsupportedOperationException("Brand New World density functions are created at runtime and are never encoded");
	}
}
