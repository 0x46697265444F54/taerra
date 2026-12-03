package net.aerulion.taerra.api.event.web;

import net.aerulion.taerra.api.event.TaerraEvent;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An event about one web map session: a player signed in on one device, through a {@code /taerra
 * login} link or a pairing code.
 */
@ApiStatus.NonExtendable
public abstract class WebSessionEvent extends TaerraEvent {

  private final @NotNull OfflinePlayer player;
  private final boolean inGame;
  private final @Nullable String browser;
  private final @Nullable String os;

  /**
   * Creates an event about a session.
   *
   * @param player the player the session belongs to
   * @param inGame the legacy session flag
   * @param browser the browser the session was opened in, if known
   * @param os the operating system the session was opened on, if known
   */
  @ApiStatus.Internal
  protected WebSessionEvent(
      final @NotNull OfflinePlayer player,
      final boolean inGame,
      final @Nullable String browser,
      final @Nullable String os) {
    super();
    this.player = player;
    this.inGame = inGame;
    this.browser = browser;
    this.os = os;
  }

  /**
   * Returns the player the session belongs to.
   *
   * @return the player
   */
  public @NotNull OfflinePlayer player() {
    return this.player;
  }

  /**
   * Legacy session flag. TAERRA creates browser sessions.
   *
   * @return the legacy session flag
   * @deprecated TAERRA creates browser sessions
   */
  @Deprecated(forRemoval = true)
  public boolean inGame() {
    return this.inGame;
  }

  /**
   * Returns the browser the session was opened in, like {@code Firefox}.
   *
   * @return the browser, or {@code null} if unknown
   */
  public @Nullable String browser() {
    return this.browser;
  }

  /**
   * Returns the operating system the session was opened on, like {@code Windows}.
   *
   * @return the operating system, or {@code null} if unknown
   */
  public @Nullable String os() {
    return this.os;
  }
}
