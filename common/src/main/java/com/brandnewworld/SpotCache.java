package com.brandnewworld;

/**
 * A small per thread memory of the last results of a column lookup.
 *
 * <p>Minecraft samples several functions at the same column many times in a row (every biome
 * parameter at every height, every wrapped noise of the terrain), and the island lookups only depend
 * on the column. The lookups are pure functions of the column, so returning a remembered result
 * gives exactly the same answer, only faster.
 *
 * @param <T> the result type; a stored null is told apart from an empty slot
 */
public final class SpotCache<T> {
	private static final int SIZE = 256;
	private static final Object NONE = new Object();

	private final ThreadLocal<Slots> slots = ThreadLocal.withInitial(Slots::new);

	private static final class Slots {
		final long[] keys = new long[SIZE];
		final Object[] values = new Object[SIZE];
	}

	/** Computes the result for a column. */
	@FunctionalInterface
	public interface Lookup<T> {
		T at(int x, int z);
	}

	@SuppressWarnings("unchecked")
	public T get(int x, int z, Lookup<T> lookup) {
		Slots cache = slots.get();
		long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
		int index = (x * 0x9E3779B1 + z * 0x632BE5AB) >>> 24;
		Object value = cache.values[index];
		if (value != null && cache.keys[index] == key) {
			return value == NONE ? null : (T) value;
		}
		T result = lookup.at(x, z);
		cache.keys[index] = key;
		cache.values[index] = result == null ? NONE : result;
		return result;
	}
}
