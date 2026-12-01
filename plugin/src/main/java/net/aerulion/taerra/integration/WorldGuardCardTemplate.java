package net.aerulion.taerra.integration;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.aerulion.taerra.api.marker.AreaMarkerCard;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record WorldGuardCardTemplate(
    @NotNull String title, boolean showLayer, boolean showCoordinates, @NotNull List<Row> rows) {

  private static final @NotNull Pattern PLACEHOLDER =
      Pattern.compile("\\{(region|owners|members|priority|world)}");

  private static final @NotNull List<Row> DEFAULT_ROWS =
      List.of(new Row("Members", "{members}", null, true));

  static @NotNull WorldGuardCardTemplate read(final @Nullable ConfigurationSection card) {
    if (card == null) {
      return new WorldGuardCardTemplate("{region}", true, true, DEFAULT_ROWS);
    }
    return new WorldGuardCardTemplate(
        card.getString("title", "{region}"),
        card.getBoolean("show-layer", true),
        card.getBoolean("show-coordinates", true),
        card.isList("rows")
            ? card.getMapList("rows").stream().map(Row::read).toList()
            : DEFAULT_ROWS);
  }

  @NotNull
  AreaMarkerCard render(final @NotNull Map<String, String> values) {
    return new AreaMarkerCard(
        expand(this.title, values),
        this.showLayer,
        this.showCoordinates,
        this.rows.stream().map(row -> row.render(values)).filter(Objects::nonNull).toList());
  }

  static @NotNull String expand(
      final @NotNull String template, final @NotNull Map<String, String> values) {
    return PLACEHOLDER
        .matcher(template)
        .replaceAll(match -> Matcher.quoteReplacement(values.get(match.group(1))));
  }

  static boolean empty(final @NotNull String template, final @NotNull Map<String, String> values) {
    return template.isBlank()
        || PLACEHOLDER
            .matcher(template)
            .results()
            .anyMatch(match -> values.get(match.group(1)).isBlank());
  }

  record Row(
      @NotNull String label, @NotNull String text, @Nullable String ifEmpty, boolean omitIfEmpty) {

    static @NotNull Row read(final @NotNull Map<?, ?> row) {
      return new Row(
          row.get("label") instanceof String label ? label : "",
          row.get("text") instanceof String text ? text : "",
          row.get("if-empty") instanceof String fallback ? fallback : null,
          Boolean.TRUE.equals(row.get("omit-if-empty")));
    }

    @Nullable
    AreaMarkerCard.Row render(final @NotNull Map<String, String> values) {
      final boolean empty = empty(this.text, values);
      if (empty && this.ifEmpty != null) {
        return new AreaMarkerCard.Row(expand(this.label, values), expand(this.ifEmpty, values));
      }
      if (empty && this.omitIfEmpty) {
        return null;
      }
      return new AreaMarkerCard.Row(expand(this.label, values), expand(this.text, values));
    }
  }
}
