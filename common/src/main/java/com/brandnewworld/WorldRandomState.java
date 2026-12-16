package com.brandnewworld;

import com.brandnewworld.sky.SkyLayout;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctionCompiler;
import org.jspecify.annotations.Nullable;

/**
 * Implemented on Minecraft's RandomState by a mixin. Gives access to its density function compiler
 * and remembers the sky island layout of the dimension, if it has one.
 */
public interface WorldRandomState {
	DensityFunctionCompiler brandNewWorld$compiler();

	@Nullable SkyLayout brandNewWorld$skyLayout();

	void brandNewWorld$setSkyLayout(SkyLayout layout);
}
