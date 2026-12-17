package com.brandnewworld;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * A sampling position moved somewhere else, used to read an island's terrain or climate from its
 * own place in the world. Keeps the blender of the original position.
 */
public record ShiftedContext(DensityFunction.FunctionContext parent, int blockX, int blockY, int blockZ) implements DensityFunction.FunctionContext {
	@Override
	public Blender getBlender() {
		return parent.getBlender();
	}
}
