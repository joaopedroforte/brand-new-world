package com.brandnewworld.mixin;

import com.brandnewworld.WorldRandomState;
import com.brandnewworld.sky.SkyLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.PlayerRespawnLogic;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps the world spawn and the respawn points around it off the sky islands.
 *
 * <p>Minecraft spawns players on the highest block of a column, which is the top of a sky island
 * when one floats above. Those columns are rejected, so the spawn search moves on to the next column
 * and players start on the ground, or on the central ocean island. The terrain itself is unchanged.
 * Optional: when another mod replaces this method the hook is skipped instead of failing.
 */
@Mixin(PlayerRespawnLogic.class)
public abstract class PlayerRespawnLogicMixin {
	@Inject(method = "getOverworldRespawnPos", at = @At("RETURN"), cancellable = true, require = 0)
	private static void brandNewWorld$avoidSkyIslands(ServerLevel level, int x, int z, CallbackInfoReturnable<BlockPos> cir) {
		BlockPos pos = cir.getReturnValue();
		if (pos == null) {
			return;
		}
		SkyLayout layout = ((WorldRandomState) (Object) level.getChunkSource().randomState()).brandNewWorld$skyLayout();
		if (layout != null && layout.isInsideIsland(x, pos.getY() - 1, z)) {
			cir.setReturnValue(null);
		}
	}
}
