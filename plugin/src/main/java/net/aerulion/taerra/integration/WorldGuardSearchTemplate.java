package net.aerulion.taerra.integration;

import java.util.Map;
import net.aerulion.taerra.api.marker.AreaMarkerSearch;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record WorldGuardSearchTemplate(
    @NotNull String title, @Nullable String subtitle, @NotNull String subtitleIfEmpty) {

  static @NotNull WorldGuardSearchTemplate read(final @Nullable ConfigurationSection search) {
    if (search == null) {
      return new WorldGuardSearchTemplate("{region}", null, "");
    }
    return new WorldGuardSearchTemplate(
        search.getString("title", "{region}"),
        search.getString("subtitle"),
        search.getString("subtitle-if-empty", ""));
  }

  @Nullable
  AreaMarkerSearch render(final @NotNull Map<String, String> values) {
    final @NotNull String region = values.get("region");
    final @NotNull String expandedTitle = WorldGuardCardTemplate.expand(this.title, values);
    final @NotNull String title = expandedTitle.isBlank() ? region : expandedTitle;
    final @Nullable String subtitle =
        this.subtitle == null
            ? null
            : this.subtitle.isBlank()
                ? ""
                : WorldGuardCardTemplate.expand(
                        WorldGuardCardTemplate.empty(this.subtitle, values)
                            ? this.subtitleIfEmpty
                            : this.subtitle,
                        values)
                    .strip();
    return title.equals(region) && subtitle == null ? null : new AreaMarkerSearch(title, subtitle);
  }
}
