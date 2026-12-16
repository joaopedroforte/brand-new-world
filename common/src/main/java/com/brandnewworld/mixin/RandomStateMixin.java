package com.brandnewworld.mixin;

import com.brandnewworld.WorldRandomState;
import com.brandnewworld.sky.SkyLayout;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctionCompiler;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Exposes the compiler of a RandomState and stores the sky island layout of its dimension.
 */
@Mixin(RandomState.class)
public abstract class RandomStateMixin implements WorldRandomState {
	@Shadow
	@Final
	private DensityFunctionCompiler densityFunctionCompiler;

	@Unique
	private volatile @Nullable SkyLayout brandNewWorld$skyLayout;

	@Override
	public DensityFunctionCompiler brandNewWorld$compiler() {
		return this.densityFunctionCompiler;
	}

	@Override
	public @Nullable SkyLayout brandNewWorld$skyLayout() {
		return this.brandNewWorld$skyLayout;
	}

	@Override
	public void brandNewWorld$setSkyLayout(SkyLayout layout) {
		this.brandNewWorld$skyLayout = layout;
	}
}
