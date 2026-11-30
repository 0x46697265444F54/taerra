package net.aerulion.taerra.api.marker;

import java.util.List;
import org.jetbrains.annotations.NotNull;

/**
 * The plain-text content of an area marker's click card.
 *
 * @param title the card title, empty to hide it
 * @param showLayer whether to show the layer name
 * @param showCoordinates whether to show the coordinate summary
 * @param rows the ordered detail rows
 */
public record AreaMarkerCard(
    @NotNull String title, boolean showLayer, boolean showCoordinates, @NotNull List<Row> rows) {

  public AreaMarkerCard {
    rows = List.copyOf(rows);
  }

  /** A plain-text label and value. */
  public record Row(@NotNull String label, @NotNull String text) {}
}
