package net.aerulion.taerra.rendering.sample;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Namespaced biome keys, cached so a render does not build a string for every pixel. */
public final class BiomeKeys {

  private static final @NotNull Map<Biome, String> KEYS = new ConcurrentHashMap<>();

  private BiomeKeys() {}

  public static @Nullable String of(final @Nullable Biome biome) {
    return biome == null ? null : KEYS.computeIfAbsent(biome, key -> key.key().asString());
  }
}
