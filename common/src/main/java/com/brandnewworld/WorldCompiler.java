package com.brandnewworld;

import com.brandnewworld.sea.IslandRewriteRule;
import com.brandnewworld.sky.SkyRewriteRule;

/**
 * Implemented on Minecraft's DensityFunctionCompiler by a mixin. A dimension can set one rule for
 * each kind of island; dimensions that set none compile exactly as in vanilla.
 */
public interface WorldCompiler {
	/** Applied when a sampler is requested: adds the sky islands to the top level router functions. */
	void brandNewWorld$setSkyRule(SkyRewriteRule rule);

	/** Applied right before compilation, to the whole tree: turns the ground into ocean islands. */
	void brandNewWorld$setSeaRule(IslandRewriteRule rule);
}
