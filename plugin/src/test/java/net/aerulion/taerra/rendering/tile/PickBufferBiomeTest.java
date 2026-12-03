package net.aerulion.taerra.rendering.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PickBufferBiomeTest {

  private static final int SIZE = 4;

  @Test
  @DisplayName("biomes survive encoding")
  void biomesRoundTrip() throws Exception {
    final int[] depth = new int[SIZE * SIZE];
    final int[] height = new int[SIZE * SIZE];
    final String[] biome = new String[SIZE * SIZE];
    Arrays.fill(height, 64);
    Arrays.fill(biome, "minecraft:plains");
    biome[5] = "minecraft:dark_forest";
    biome[6] = null;
    depth[7] = PickBuffer.UNPAINTED;

    final PickBuffer decoded =
        PickBuffer.decode(new PickBuffer(SIZE, depth, height, biome, 1, 0).encode());

    assertNotNull(decoded);
    assertEquals("minecraft:plains", decoded.biome(0, 0));
    assertEquals("minecraft:dark_forest", decoded.biome(1, 1));
    assertNull(decoded.biome(2, 1));
    assertNull(decoded.biome(3, 1));
    assertEquals(64, decoded.cell(1, 1)[1]);
  }

  @Test
  @DisplayName("buffers without biomes still decode")
  void withoutBiomes() throws Exception {
    final PickBuffer decoded =
        PickBuffer.decode(
            new PickBuffer(SIZE, new int[SIZE * SIZE], new int[SIZE * SIZE]).encode());

    assertNotNull(decoded);
    assertNull(decoded.biome(0, 0));
  }
}
