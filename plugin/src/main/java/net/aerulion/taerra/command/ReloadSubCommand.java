package net.aerulion.taerra.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.config.WebSettings;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.web.http.TaerraWebServer;
import net.kyori.adventure.key.KeyPattern;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public final class ReloadSubCommand implements TaerraSubCommand {

  private final @NotNull Plugin plugin;
  private final @NotNull TaerraWebServer webServer;
  private final @NotNull WebSettings web;
  private final @NotNull Consumer<FileConfiguration> refreshSettings;

  public ReloadSubCommand(
      final @NotNull Plugin plugin,
      final @NotNull TaerraWebServer webServer,
      final @NotNull WebSettings web,
      final @NotNull Consumer<FileConfiguration> refreshSettings) {
    super();
    this.plugin = plugin;
    this.webServer = webServer;
    this.web = web;
    this.refreshSettings = refreshSettings;
  }

  @Override
  @KeyPattern.Value
  public @NotNull String name() {
    return "reload";
  }

  @Override
  public @NotNull List<TaerraPermission> permissions() {
    return List.of(TaerraPermission.RELOAD);
  }

  @Override
  public @NotNull LiteralArgumentBuilder<CommandSourceStack> command() {
    return builder().executes(this::reload);
  }

  private int reload(final @NotNull CommandContext<CommandSourceStack> context) {
    try {
      // Bukkit's reload falls back to defaults if the file cannot be parsed.
      new YamlConfiguration().load(new File(this.plugin.getDataFolder(), "config.yml"));
      final @NotNull FileConfiguration previous = this.plugin.getConfig();
      this.plugin.reloadConfig();
      this.refreshSettings.accept(previous);
    } catch (final Exception e) {
      this.plugin.getLogger().log(Level.WARNING, "Failed to reload config.yml", e);
      feedback(context, Messages.error("reload.config_failed"));
      return 0;
    }

    final @NotNull CommandSender sender = sender(context);
    this.plugin
        .getServer()
        .getScheduler()
        .runTaskAsynchronously(this.plugin, () -> restartWeb(sender));
    return SUCCESS;
  }

  private void restartWeb(final @NotNull CommandSender sender) {
    try {
      this.webServer.restart();
      if (this.webServer.running()) {
        sender.sendMessage(Messages.success("reload.success"));
        return;
      }
      if (!this.web.enabled()) {
        sender.sendMessage(Messages.success("reload.web_disabled"));
        return;
      }
    } catch (final Exception e) {
      this.plugin.getLogger().log(Level.WARNING, "Failed to restart the web server", e);
    }
    sender.sendMessage(Messages.error("reload.web_failed"));
  }
}
