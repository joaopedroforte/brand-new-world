package com.brandnewworld.mixin;

import net.minecraft.world.level.chunk.CarvingMask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the extra mask of a carving mask, so the sky islands can be added to it. */
@Mixin(CarvingMask.class)
public interface CarvingMaskAccessor {
	@Accessor("additionalMask")
	CarvingMask.Mask brandNewWorld$additionalMask();
}
