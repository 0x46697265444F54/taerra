package net.aerulion.taerra.rendering.iso;

import net.aerulion.taerra.rendering.style.MapStyle;

final class IsoStyle {

  private static final float TERRAIN_SATURATION = 0.87f;
  private static final float WATER_SATURATION = 0.72f;
  private static final float WATER_BRIGHTNESS = 0.92f;

  private IsoStyle() {}

  static int tone(final int argb, final boolean water) {
    return MapStyle.tone(
        argb, water ? WATER_SATURATION : TERRAIN_SATURATION, water ? WATER_BRIGHTNESS : 1.0f);
  }
}
