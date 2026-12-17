package com.brandnewworld.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.brandnewworld.WorldRandomState;
import com.brandnewworld.sky.SkyLayout;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Keeps carvers (the old cave and canyon carvers) out of the sky islands, so islands never get caves.
 * Optional: when another mod replaces this method the hook is skipped instead of crashing the game.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
	@ModifyVariable(method = "applyCarvingMask", at = @At("HEAD"), argsOnly = true, require = 0)
	private CarvingMask.Filter brandNewWorld$protectIslands(
		CarvingMask.Filter filter,
		@Local(argsOnly = true) ChunkAccess chunk,
		@Local(argsOnly = true) RandomState randomState
	) {
		SkyLayout layout = ((WorldRandomState) (Object) randomState).brandNewWorld$skyLayout();
		if (layout == null) {
			return filter;
		}
		ChunkPos pos = chunk.getPos();
		int minX = pos.getMinBlockX();
		int minZ = pos.getMinBlockZ();
		return (x, y, z) -> (filter == null || filter.test(x, y, z)) && !layout.isInsideIsland(minX + x, y, minZ + z);
	}
}
