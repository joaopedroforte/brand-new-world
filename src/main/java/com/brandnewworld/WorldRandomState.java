package com.brandnewworld;

import com.brandnewworld.sky.SkyLayout;
import javax.annotation.Nullable;

/**
 * Implemented on Minecraft's RandomState by a mixin. Remembers the sky island layout of the
 * dimension, if it has one.
 */
public interface WorldRandomState {
	@Nullable SkyLayout brandNewWorld$skyLayout();

	void brandNewWorld$setSkyLayout(SkyLayout layout);
}
