package com.brandnewworld.neoforge;

import com.brandnewworld.BrandNewWorld;
import com.brandnewworld.config.BrandNewWorldConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

/**
 * NeoForge entry point. NeoForge loads the mod's data and assets on its own, and world generation
 * is handled by the shared mixins, so only the config file and the settings screen are set up here.
 */
@Mod(BrandNewWorld.MOD_ID)
public final class BrandNewWorldNeoForge {
	public BrandNewWorldNeoForge(ModContainer container, Dist dist) {
		BrandNewWorldConfig.init(FMLPaths.CONFIGDIR.get());
		if (dist.isClient()) {
			// Kept in a separate class so dedicated servers never load client code.
			BrandNewWorldNeoForgeClient.registerConfigScreen(container);
		}
	}
}
