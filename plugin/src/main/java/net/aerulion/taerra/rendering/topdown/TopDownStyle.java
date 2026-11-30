package net.aerulion.taerra.rendering.topdown;

import net.aerulion.taerra.rendering.style.MapStyle;
import org.jetbrains.annotations.NotNull;

final class TopDownStyle {

  private static final float TERRAIN_SATURATION = 0.76f;
  private static final float WATER_SATURATION = 0.58f;
  private static final float WATER_BRIGHTNESS = 0.86f;

  private TopDownStyle() {}

  static float relief(
      final @NotNull SurfaceGrid surface,
      final int @NotNull [] heights,
      final int x,
      final int z,
      final boolean water) {
    final float rim =
        0.07f * edge(surface.drop(heights, x, z, x - 1, z))
            + 0.10f * edge(surface.drop(heights, x, z, x, z - 1));
    final float shadow =
        0.10f * edge(surface.drop(heights, x, z, x + 1, z))
            + 0.14f * edge(surface.drop(heights, x, z, x, z + 1));
    return 1.0f + Math.clamp(rim - shadow, -0.26f, 0.15f) * (water ? 0.55f : 1.0f);
  }

  private static float edge(final int drop) {
    // Give single-block steps a visible edge, then taper the increase for cliffs.
    return switch (drop) {
      case 1 -> 1.0f;
      case 2 -> 1.2f;
      case 3 -> 1.35f;
      default -> drop < 1 ? 0.0f : 1.5f;
    };
  }

  static int tone(final int argb, final boolean water, final float relief) {
    return MapStyle.tone(
        argb,
        water ? WATER_SATURATION : TERRAIN_SATURATION,
        relief * (water ? WATER_BRIGHTNESS : 1.0f));
  }
}
