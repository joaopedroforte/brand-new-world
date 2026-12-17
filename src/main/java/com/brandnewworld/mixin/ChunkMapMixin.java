package com.brandnewworld.mixin;

import com.brandnewworld.WorldSetup;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderGetter;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hooks into the creation of a dimension's RandomState, which every part of world generation
 * (terrain, biomes, structures, spawn search) reads from. New overworlds get their islands planned
 * here, and the plan is applied while the RandomState is created, before anything is generated.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
	@WrapOperation(
		method = "<init>",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/RandomState;create(Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;Lnet/minecraft/core/HolderGetter;J)Lnet/minecraft/world/level/levelgen/RandomState;"
		)
	)
	private RandomState brandNewWorld$createRandomState(
		NoiseGeneratorSettings settings,
		HolderGetter<NormalNoise.NoiseParameters> noises,
		long seed,
		Operation<RandomState> original,
		@Local(argsOnly = true) ServerLevel level,
		@Local(argsOnly = true) LevelStorageSource.LevelStorageAccess storage,
		@Local(argsOnly = true) ChunkGenerator generator
	) {
		WorldSetup.Plan plan = WorldSetup.prepare(generator, level, storage, seed);
		return WorldSetup.withPlan(plan, () -> original.call(settings, noises, seed));
	}
}
