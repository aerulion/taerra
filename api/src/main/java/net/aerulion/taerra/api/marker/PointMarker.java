package net.aerulion.taerra.api.marker;

import java.util.Map;
import net.aerulion.taerra.api.Position;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A single position, drawn as its icon on a badge in its color. Create one with {@link
 * Marker#point}.
 */
@ApiStatus.NonExtendable
public sealed interface PointMarker extends Marker permits PointMarkerImpl {

  /**
   * Returns the point's position.
   *
   * @return the position
   */
  @NotNull
  Position position();

  /**
   * Returns the key of the icon on the point's badge.
   *
   * @return the icon's key, or {@code null} for the layer's icon or the default one
   * @see MarkerIcons
   */
  @Nullable
  String icon();

  /**
   * Returns a copy with another icon. The key need not be registered yet; until it is, the marker
   * shows its layer's icon or the default one.
   *
   * @param icon the icon's key, or {@code null} for the layer's icon or the default one
   * @return the copy
   * @throws IllegalArgumentException if the icon is not a key
   * @see MarkerIcons
   */
  @NotNull
  PointMarker withIcon(@Nullable String icon);

  /**
   * Returns a copy with another color.
   *
   * @param color the new color as {@code 0xRRGGBB}; alpha is ignored
   * @return the copy
   */
  @Override
  @NotNull
  PointMarker withColor(int color);

  /**
   * Returns a copy with other popup rows, replacing all current ones.
   *
   * @param details the rows as name to value, in the map's iteration order
   * @return the copy
   */
  @Override
  @NotNull
  PointMarker withDetails(@NotNull Map<String, String> details);

  /**
   * Returns a copy with another description.
   *
   * @param description the text shown in the popup, or {@code null} for none
   * @return the copy
   */
  @Override
  @NotNull
  PointMarker withDescription(@Nullable String description);
}
