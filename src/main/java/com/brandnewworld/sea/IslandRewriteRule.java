package com.brandnewworld.sea;

import com.brandnewworld.BrandNewWorld;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * Rewrites the noise router of a dimension before Minecraft wires it.
 *
 * <p>Every place that samples one of the vanilla climate noises is wrapped in an
 * {@link IslandDensityFunction}. Everything else (caves, ores, aquifers, surface rules, and any
 * change made by other mods or datapacks) is left exactly as it is, which keeps vanilla and modded
 * biomes and structures working normally.
 *
 * <p>Datapacks and mods that replace one of these noises with their own are supported as well: when a
 * climate slot of the noise router is driven by a single noise that is not the vanilla one, that
 * noise is wrapped instead.
 */
public final class IslandRewriteRule implements DensityFunction.Visitor {
	/** Noises that decide the biome temperature and humidity. */
	private static final Set<ResourceKey<NormalNoise.NoiseParameters>> CLIMATE_NOISES = Set.of(Noises.TEMPERATURE, Noises.VEGETATION);

	private static final Set<ResourceKey<NormalNoise.NoiseParameters>> VANILLA_NOISES = Set.of(
		Noises.CONTINENTALNESS, Noises.TEMPERATURE, Noises.VEGETATION, Noises.EROSION, Noises.RIDGE);

	private final IslandLayout layout;
	/** Replacement noises found in the noise router, with the mode they need. */
	private final Map<ResourceKey<NormalNoise.NoiseParameters>, IslandDensityFunction.Mode> replacements = new HashMap<>();

	public IslandRewriteRule(IslandLayout layout, NoiseRouter router) {
		this.layout = layout;
		findReplacement(router.continents(), IslandDensityFunction.Mode.CONTINENTS);
		findReplacement(router.temperature(), IslandDensityFunction.Mode.CLIMATE);
		findReplacement(router.vegetation(), IslandDensityFunction.Mode.CLIMATE);
		findReplacement(router.erosion(), IslandDensityFunction.Mode.EROSION);
		findReplacement(router.ridges(), IslandDensityFunction.Mode.RIDGES);
	}

	/** Rewrites every function of a router. */
	public NoiseRouter rewrite(NoiseRouter router) {
		return router.mapAll(this);
	}

	/** Rewrites one function. */
	public DensityFunction rewrite(DensityFunction function) {
		return function.mapAll(this);
	}

	/** The noise a function samples, when it is one of the vanilla noise functions. */
	public static @Nullable DensityFunction.NoiseHolder noiseOf(DensityFunction function) {
		if (function instanceof DensityFunctions.ShiftedNoise shifted) {
			return shifted.noise();
		}
		if (function instanceof DensityFunctions.Noise noise) {
			return noise.noise();
		}
		return null;
	}

	/**
	 * Called for every node, children first. Noise functions are wrapped with their shift inputs, so
	 * an island moves the whole sample, as when the noise is read somewhere else.
	 */
	@Override
	public DensityFunction apply(DensityFunction function) {
		if (function instanceof IslandDensityFunction) {
			return function;
		}
		DensityFunction.NoiseHolder noise = noiseOf(function);
		if (noise == null) {
			return function;
		}
		IslandDensityFunction.Mode mode = modeOf(noise.noiseData());
		return mode != null ? new IslandDensityFunction(function, layout, mode) : function;
	}

	private @Nullable IslandDensityFunction.Mode modeOf(Holder<NormalNoise.NoiseParameters> holder) {
		if (holder.is(Noises.CONTINENTALNESS)) {
			return IslandDensityFunction.Mode.CONTINENTS;
		}
		for (ResourceKey<NormalNoise.NoiseParameters> key : CLIMATE_NOISES) {
			if (holder.is(key)) {
				return IslandDensityFunction.Mode.CLIMATE;
			}
		}
		if (holder.is(Noises.EROSION)) {
			return IslandDensityFunction.Mode.EROSION;
		}
		if (holder.is(Noises.RIDGE)) {
			return IslandDensityFunction.Mode.RIDGES;
		}
		return holder.unwrapKey().map(replacements::get).orElse(null);
	}

	/** Remembers the noise of a router slot when it is a single noise other than the vanilla one. */
	private void findReplacement(DensityFunction slot, IslandDensityFunction.Mode mode) {
		Set<ResourceKey<NormalNoise.NoiseParameters>> found = new HashSet<>();
		boolean[] unnamed = {false};
		slot.mapAll(new DensityFunction.Visitor() {
			@Override
			public DensityFunction apply(DensityFunction function) {
				return function;
			}

			@Override
			public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noise) {
				// The offset noise only moves the other noises around.
				if (!noise.noiseData().is(Noises.SHIFT)) {
					noise.noiseData().unwrapKey().ifPresentOrElse(found::add, () -> unnamed[0] = true);
				}
				return noise;
			}
		});
		if (found.stream().anyMatch(VANILLA_NOISES::contains)) {
			return;
		}
		if (found.size() == 1 && !unnamed[0]) {
			replacements.putIfAbsent(found.iterator().next(), mode);
		} else if (!found.isEmpty() || unnamed[0]) {
			// Several noises mixed together cannot be moved apart safely, so they are left alone.
			BrandNewWorld.LOGGER.warn("The {} terrain of this world comes from custom noises, islands may not shape it", mode);
		}
	}
}
