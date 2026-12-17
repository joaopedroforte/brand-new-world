package com.brandnewworld.neoforge;

import com.brandnewworld.client.ConfigScreen;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only setup: makes the "Config" button in NeoForge's mod list open the settings screen.
 */
final class BrandNewWorldNeoForgeClient {
	private BrandNewWorldNeoForgeClient() {
	}

	static void registerConfigScreen(ModContainer container) {
		container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new ConfigScreen(parent));
	}
}
