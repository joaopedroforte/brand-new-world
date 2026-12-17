package com.brandnewworld.sky;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Holds a function of the island world and keeps other rewrites out of it.
 *
 * <p>The ocean island rule of this mod, and other mods that reshape the overworld, rewrite the
 * density functions of the noise router. The ground below the sky islands should follow them, but
 * the islands themselves should not, or they would change shape and biome. Minecraft's own visitors
 * (noise wiring, per chunk caches and interpolation, the biome sampler) still reach inside, which
 * generation needs; visitors from anywhere else see this function as a leaf.
 *
 * <p>Created at runtime only and never saved, so it has no codec.
 */
public record IslandWorldFunction(DensityFunction input) implements DensityFunction {
	@Override
	public double compute(FunctionContext context) {
		return input.compute(context);
	}

	@Override
	public void fillArray(double[] values, ContextProvider provider) {
		input.fillArray(values, provider);
	}

	@Override
	public DensityFunction mapAll(Visitor visitor) {
		if (!isMinecraftVisitor(visitor)) {
			return visitor.apply(this);
		}
		DensityFunction mapped = input.mapAll(visitor);
		return visitor.apply(mapped == input ? this : new IslandWorldFunction(mapped));
	}

	private static boolean isMinecraftVisitor(Visitor visitor) {
		return visitor.getClass().getName().startsWith("net.minecraft.");
	}

	@Override
	public double minValue() {
		return input.minValue();
	}

	@Override
	public double maxValue() {
		return input.maxValue();
	}

	@Override
	public KeyDispatchDataCodec<? extends DensityFunction> codec() {
		throw new UnsupportedOperationException("Brand New World density functions are created at runtime and are never encoded");
	}
}
