package com.brandnewworld.fabric;

import com.brandnewworld.client.ConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Opens the settings screen from Mod Menu. This class is only loaded when Mod Menu is installed;
 * Mod Menu is not required to run the mod.
 */
public final class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return ConfigScreen::new;
	}
}
