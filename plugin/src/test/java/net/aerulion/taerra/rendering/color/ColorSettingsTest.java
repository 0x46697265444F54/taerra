package net.aerulion.taerra.rendering.color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ColorSettingsTest {

  @TempDir Path directory;

  @Test
  void biomeOverridesFallBackToGlobalAndServerTints() throws Exception {
    final Path file = this.directory.resolve("colors.yml");
    Files.writeString(
        file,
        """
        tints:
          foliage: '#112233'
        biomes:
          example.pack:custom_forest:
            water: '#aabbcc'
        blocks:
          oak_leaves:
            color: '#123456'
            side: '#654321'
            tint: foliage
            opacity: 0.5
        """);

    final ColorSettings settings = ColorSettings.load(file.toFile());
    final BiomeColors server = new BiomeColors(new TintColors(1, 2, 3, 4), true);
    assertEquals(
        new BiomeColors(new TintColors(0xaabbcc, 2, 0x112233, 4), true),
        settings.biome("example.pack:custom_forest", server));
    assertEquals(
        new BiomeColors(new TintColors(1, 2, 0x112233, 4), true),
        settings.biome("minecraft:swamp", server));
    assertEquals(
        new ColorSettings.Block(0x123456, 0x654321, 128, true, BiomeTint.FOLIAGE),
        settings.block("minecraft:oak_leaves"));
    assertTrue(settings.hasTransparentBlocks());
  }

  @Test
  void reportsInvalidOpacityWithItsConfigurationPath() throws Exception {
    final Path file = this.directory.resolve("colors.yml");
    Files.writeString(file, "blocks:\n  minecraft:oak_leaves:\n    opacity: 1.5\n");
    final InvalidConfigurationException exception =
        assertThrows(InvalidConfigurationException.class, () -> ColorSettings.load(file.toFile()));
    assertTrue(exception.getMessage().contains("blocks/minecraft:oak_leaves/opacity"));
  }
}
