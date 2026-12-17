package com.brandnewworld.mixin;

import com.brandnewworld.WorldRandomState;
import com.brandnewworld.sky.SkyLayout;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps carvers (the old cave and canyon carvers) out of the sky islands, so islands never get caves.
 * Carvers skip every position the carving mask reports as already carved.
 * Optional: when another mod replaces this method the hook is skipped instead of crashing the game.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
	@ModifyExpressionValue(
		method = "applyCarvers",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ProtoChunk;getOrCreateCarvingMask(Lnet/minecraft/world/level/levelgen/GenerationStep$Carving;)Lnet/minecraft/world/level/chunk/CarvingMask;"),
		require = 0
	)
	private CarvingMask brandNewWorld$protectIslands(
		CarvingMask mask,
		@Local(argsOnly = true) ChunkAccess chunk,
		@Local(argsOnly = true) RandomState randomState
	) {
		SkyLayout layout = ((WorldRandomState) (Object) randomState).brandNewWorld$skyLayout();
		if (layout == null) {
			return mask;
		}
		CarvingMask.Mask previous = ((CarvingMaskAccessor) mask).brandNewWorld$additionalMask();
		ChunkPos pos = chunk.getPos();
		int minX = pos.getMinBlockX();
		int minZ = pos.getMinBlockZ();
		// Positions are relative to the chunk; heights are absolute.
		mask.setAdditionalMask((x, y, z) -> previous.test(x, y, z) || layout.isInsideIsland(minX + (x & 15), y, minZ + (z & 15)));
		return mask;
	}
}
