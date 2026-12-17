package com.brandnewworld.mixin;

import com.brandnewworld.WorldRandomState;
import com.brandnewworld.WorldSetup;
import com.brandnewworld.sky.SkyLayout;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import javax.annotation.Nullable;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies the island plan of a dimension to its noise router, right before Minecraft wires the
 * router to its noises, and stores the sky island layout of the dimension.
 *
 * <p>Dimensions without a plan are not affected at all.
 */
@Mixin(RandomState.class)
public abstract class RandomStateMixin implements WorldRandomState {
	@Unique
	private volatile @Nullable SkyLayout brandNewWorld$skyLayout;

	@WrapOperation(
		method = "<init>",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/NoiseRouter;mapAll(Lnet/minecraft/world/level/levelgen/DensityFunction$Visitor;)Lnet/minecraft/world/level/levelgen/NoiseRouter;"
		)
	)
	private NoiseRouter brandNewWorld$addIslands(NoiseRouter router, DensityFunction.Visitor wiring, Operation<NoiseRouter> original) {
		WorldSetup.Plan plan = WorldSetup.pending();
		if (plan != null) {
			// The wiring helper keeps no state that depends on order, so functions wired on their own
			// share the noise instances of the router.
			router = plan.apply(router, (RandomState) (Object) this, function -> function.mapAll(wiring));
		}
		return original.call(router, wiring);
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
