package com.brandnewworld.fabric;

import com.brandnewworld.config.BrandNewWorldConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Fabric entry point. World generation itself is handled by the shared mixins, so the only
 * thing to do here is load the config file.
 */
public final class BrandNewWorldFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		BrandNewWorldConfig.init(FabricLoader.getInstance().getConfigDir());
	}
}
