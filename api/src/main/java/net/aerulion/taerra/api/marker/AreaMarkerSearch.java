package net.aerulion.taerra.api.marker;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Custom search result text for an area. A null subtitle uses the layer name. An empty subtitle
 * hides it.
 */
public record AreaMarkerSearch(@NotNull String title, @Nullable String subtitle) {}
