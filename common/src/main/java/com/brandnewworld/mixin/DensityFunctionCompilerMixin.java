package com.brandnewworld.mixin;

import com.brandnewworld.WorldCompiler;
import com.brandnewworld.sea.IslandRewriteRule;
import com.brandnewworld.sky.SkyRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctionCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Applies the island rules of a dimension to its density functions. Compiled samplers are cached by
 * Minecraft, so each rule runs once per function. Dimensions without islands set no rule and are
 * not affected at all.
 *
 * <p>The sky rule runs first, when a sampler is requested: it swaps the top level router functions
 * for versions with the sky islands added. The sea rule runs afterwards, right before compilation,
 * and rewrites the whole tree, so the ground below the sky islands becomes ocean islands. The sky
 * islands themselves are held in a node the sea rule cannot enter, so they stay unchanged.
 */
@Mixin(DensityFunctionCompiler.class)
public abstract class DensityFunctionCompilerMixin implements WorldCompiler {
	@Unique
	private volatile SkyRewriteRule brandNewWorld$skyRule;
	@Unique
	private volatile IslandRewriteRule brandNewWorld$seaRule;

	@Override
	public void brandNewWorld$setSkyRule(SkyRewriteRule rule) {
		this.brandNewWorld$skyRule = rule;
	}

	@Override
	public void brandNewWorld$setSeaRule(IslandRewriteRule rule) {
		this.brandNewWorld$seaRule = rule;
	}

	@ModifyVariable(method = "getSampler", at = @At("HEAD"), argsOnly = true)
	private DensityFunction brandNewWorld$addSkyIslands(DensityFunction function) {
		SkyRewriteRule rule = this.brandNewWorld$skyRule;
		return rule == null ? function : rule.rewrite(function);
	}

	@ModifyVariable(method = "optimizeAndCompile", at = @At("HEAD"), argsOnly = true)
	private DensityFunction brandNewWorld$addSeaIslands(DensityFunction function) {
		IslandRewriteRule rule = this.brandNewWorld$seaRule;
		return rule == null ? function : rule.rewrite(function);
	}
}
