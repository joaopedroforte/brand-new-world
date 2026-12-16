package com.brandnewworld;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared constants used by both the Fabric and the NeoForge entry points.
 */
public final class BrandNewWorld {
	public static final String MOD_ID = "brand_new_world";
	public static final String MOD_NAME = "Brand New World";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

	/**
	 * Noise settings of worlds made with the former Legacy Islands world type (Legacy Islands 1.4.0
	 * and older). They are identical to the vanilla overworld settings and are kept so those worlds
	 * still load; the key tells the mod that such a world is made of ocean islands.
	 */
	public static final ResourceKey<NoiseGeneratorSettings> LEGACY_ISLAND_NOISE_SETTINGS =
		ResourceKey.create(Registries.NOISE_SETTINGS, Identifier.fromNamespaceAndPath("legacy_islands", "overworld"));

	private BrandNewWorld() {
	}
}
