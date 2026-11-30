package net.aerulion.taerra.rendering.color;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import net.aerulion.taerra.util.HexColors;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ColorSettings {

  static final ColorSettings DEFAULTS = new ColorSettings(null, Map.of(), Map.of());

  private final @Nullable Tints defaults;
  private final @NotNull Map<String, Tints> biomes;
  private final @NotNull Map<String, Block> blocks;

  private ColorSettings(
      final @Nullable Tints defaults,
      final @NotNull Map<String, Tints> biomes,
      final @NotNull Map<String, Block> blocks) {
    this.defaults = defaults;
    this.biomes = Map.copyOf(biomes);
    this.blocks = Map.copyOf(blocks);
  }

  public static @NotNull ColorSettings load(final @NotNull JavaPlugin plugin)
      throws IOException, InvalidConfigurationException {
    final File file = new File(plugin.getDataFolder(), "colors.yml");
    if (!file.exists()) {
      plugin.saveResource("colors.yml", false);
    }
    return load(file);
  }

  static @NotNull ColorSettings load(final @NotNull File file)
      throws IOException, InvalidConfigurationException {
    final YamlConfiguration yaml = new YamlConfiguration();
    yaml.options().pathSeparator('/');
    yaml.load(file);
    final Map<String, Tints> biomes = new LinkedHashMap<>();
    final ConfigurationSection biomeSection = section(yaml, "biomes");
    if (biomeSection != null) {
      for (final String key : biomeSection.getKeys(false)) {
        biomes.put(qualified(key), readTints(section(biomeSection, key)));
      }
    }
    final Map<String, Block> blocks = new LinkedHashMap<>();
    final ConfigurationSection blockSection = section(yaml, "blocks");
    if (blockSection != null) {
      for (final String key : blockSection.getKeys(false)) {
        final ConfigurationSection entry = section(blockSection, key);
        final Integer color = rgb(entry, "color");
        final Integer top = rgb(entry, "top");
        final Integer side = rgb(entry, "side");
        final Object opacity = entry.get("opacity");
        if (opacity != null
            && (!(opacity instanceof Number number)
                || !(number.doubleValue() >= 0 && number.doubleValue() <= 1))) {
          throw invalid(entry, "opacity", "a number from 0 to 1");
        }
        final Object tint = entry.get("tint");
        final boolean explicitTint = tint != null;
        BiomeTint rule = null;
        if (explicitTint && !"none".equals(tint)) {
          try {
            rule = BiomeTint.valueOf(tint.toString().toUpperCase(Locale.ROOT).replace('-', '_'));
          } catch (final IllegalArgumentException exception) {
            throw invalid(entry, "tint", "a supported tint name");
          }
        }
        blocks.put(
            qualified(key),
            new Block(
                top == null ? color : top,
                side == null ? color : side,
                opacity == null ? 255 : (int) Math.round(((Number) opacity).doubleValue() * 255),
                explicitTint,
                rule));
      }
    }
    return new ColorSettings(readTints(section(yaml, "tints")), biomes, blocks);
  }

  private static String qualified(final String key) {
    return key.indexOf(':') < 0 ? "minecraft:" + key : key;
  }

  private static @Nullable ConfigurationSection section(
      final ConfigurationSection parent, final String key) throws InvalidConfigurationException {
    final ConfigurationSection child = parent.getConfigurationSection(key);
    if (child == null && parent.contains(key)) {
      throw invalid(parent, key, "a mapping");
    }
    return child;
  }

  private static @Nullable Integer rgb(final ConfigurationSection section, final String key)
      throws InvalidConfigurationException {
    final Object value = section.get(key);
    if (value == null) {
      return null;
    }
    if (value instanceof String hex && hex.startsWith("#")) {
      final OptionalInt parsed = HexColors.parseRgb(hex);
      if (parsed.isPresent()) {
        return parsed.getAsInt();
      }
    }
    throw invalid(section, key, "a quoted '#RRGGBB' color");
  }

  private static @NotNull Tints readTints(final @Nullable ConfigurationSection section)
      throws InvalidConfigurationException {
    return section == null
        ? new Tints(null, null, null, null)
        : new Tints(
            rgb(section, "water"),
            rgb(section, "grass"),
            rgb(section, "foliage"),
            rgb(section, "dry-foliage"));
  }

  private static InvalidConfigurationException invalid(
      final ConfigurationSection section, final String key, final String expected) {
    final String path = section.getCurrentPath();
    return new InvalidConfigurationException(
        "colors.yml: expected " + expected + " at " + (path.isEmpty() ? key : path + "/" + key));
  }

  public boolean hasTransparentBlocks() {
    return this.blocks.values().stream().anyMatch(block -> block.alpha() < 255);
  }

  @Nullable
  Block block(final String key) {
    return this.blocks.get(key);
  }

  BiomeColors biome(final String key, final BiomeColors original) {
    final Tints local = this.biomes.get(key);
    final BiomeColors base = this.defaults == null ? original : this.defaults.apply(original);
    return local == null ? base : local.apply(base);
  }

  record Block(
      @Nullable Integer top,
      @Nullable Integer side,
      int alpha,
      boolean explicitTint,
      @Nullable BiomeTint tint) {}

  private record Tints(
      @Nullable Integer water,
      @Nullable Integer grass,
      @Nullable Integer foliage,
      @Nullable Integer dryFoliage) {

    BiomeColors apply(final BiomeColors base) {
      final TintColors tint = base.tint();
      return new BiomeColors(
          new TintColors(
              this.water == null ? tint.water() : this.water,
              this.grass == null ? tint.grass() : this.grass,
              this.foliage == null ? tint.foliage() : this.foliage,
              this.dryFoliage == null ? tint.dryFoliage() : this.dryFoliage),
          this.grass == null && base.swampGrass());
    }
  }
}
