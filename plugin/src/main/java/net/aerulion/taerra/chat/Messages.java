package net.aerulion.taerra.chat;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslationStore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class Messages {

  public static final @NotNull TextColor BRAND = TextColor.color(0xd4732f);
  public static final @NotNull TextColor TEXT = NamedTextColor.GRAY;
  public static final @NotNull TextColor VALUE = NamedTextColor.WHITE;
  public static final @NotNull TextColor MUTED = NamedTextColor.GRAY;
  public static final @NotNull TextColor DIM = NamedTextColor.DARK_GRAY;
  public static final @NotNull TextColor GREEN = NamedTextColor.GREEN;
  public static final @NotNull TextColor GOLD = NamedTextColor.GOLD;
  public static final @NotNull TextColor RED = NamedTextColor.RED;

  private static final @NotNull List<Locale> LOCALES = List.of(Locale.ENGLISH, Locale.GERMAN);
  private static final @NotNull ObjectMapper MAPPER =
      new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
  private static final @NotNull Pattern PLACEHOLDER = Pattern.compile("\\{(\\d+)\\}");
  private static final int BAR_WIDTH = 20;
  private static final @NotNull Component SEPARATOR = Component.text(" ◦ ", DIM);
  private static final @NotNull Component DEFAULT_PREFIX =
      Component.textOfChildren(Component.text("TAERRA", BRAND, TextDecoration.BOLD), SEPARATOR);

  private static volatile @NotNull Component prefix = DEFAULT_PREFIX;

  private Messages() {
    super();
  }

  public static void configurePrefix(final @Nullable String value) {
    prefix =
        value == null
            ? DEFAULT_PREFIX
            : value.isBlank() ? Component.empty() : MiniMessage.miniMessage().deserialize(value);
  }

  private static @NotNull Component prefixed(final @NotNull Component content) {
    final Component label = prefix;
    return label.equals(Component.empty()) ? content : Component.textOfChildren(label, content);
  }

  public static @NotNull Translator registerTranslations(final @NotNull Plugin plugin)
      throws IOException {
    final Path dataFolder = plugin.getDataFolder().toPath();
    for (final Locale locale : LOCALES) {
      final String resource = translationFile(locale);
      if (Files.notExists(dataFolder.resolve(resource))) {
        plugin.saveResource(resource, false);
      }
    }
    return registerTranslations(dataFolder, plugin.getLogger());
  }

  static @NotNull Translator registerTranslations(final Path dataFolder, final Logger logger)
      throws IOException {
    final MiniMessageTranslationStore store =
        MiniMessageTranslationStore.create(Key.key("taerra", "messages"));
    store.defaultLocale(Locale.ENGLISH);
    for (final @NotNull Locale locale : LOCALES) {
      final String resource = translationFile(locale);
      final Map<String, String> messages = new HashMap<>();
      try (final InputStream defaults = Messages.class.getResourceAsStream("/" + resource)) {
        if (defaults == null) {
          throw new IOException("Missing bundled translations: " + resource);
        }
        readTranslations(defaults)
            .properties()
            .forEach(entry -> messages.put(entry.getKey(), format(entry.getValue().textValue())));
      }
      final Path file = dataFolder.resolve(resource);
      if (Files.exists(file)) {
        try (final InputStream overrides = Files.newInputStream(file)) {
          for (final Map.Entry<String, JsonNode> entry : readTranslations(overrides).properties()) {
            if (entry.getValue().isTextual()) {
              messages.put(entry.getKey(), format(entry.getValue().textValue()));
            } else {
              logger.warning(
                  "Invalid translation "
                      + entry.getKey()
                      + " in "
                      + file
                      + ": Expected a JSON string");
            }
          }
        } catch (final IOException exception) {
          logger.warning("Could not read " + file + ": " + exception.getMessage());
        }
      }
      store.registerAll(locale, messages);
    }
    GlobalTranslator.translator().addSource(store);
    return store;
  }

  private static @NotNull String translationFile(final @NotNull Locale locale) {
    return "lang/" + locale.getLanguage() + ".json";
  }

  private static @NotNull JsonNode readTranslations(final @NotNull InputStream input)
      throws IOException {
    final JsonNode translations = MAPPER.readTree(input);
    if (translations == null || !translations.isObject()) {
      throw new IOException("Expected a JSON object");
    }
    return translations;
  }

  private static @NotNull String format(final @NotNull String text) {
    return PLACEHOLDER.matcher(text).replaceAll("<arg:$1>");
  }

  public static @NotNull String plain(final @NotNull String key, final @NotNull Locale locale) {
    return PlainTextComponentSerializer.plainText()
        .serialize(GlobalTranslator.render(Component.translatable(key), locale));
  }

  public static @NotNull List<String> plainInEveryLocale(final @NotNull String key) {
    return LOCALES.stream().map(locale -> plain(key, locale)).toList();
  }

  public static @NotNull Component renderSuggestion(
      final @NotNull String worldName, final int chunks) {
    return info(
        "render.suggest_full",
        world(worldName),
        tr("unit.chunks", value(chunks)),
        command("/taerra render full " + worldName));
  }

  public static @NotNull Component webTeleport(
      final @NotNull String coordinates, final @NotNull String worldName) {
    return success("teleport.done", copyable(coordinates), world(worldName));
  }

  public static @NotNull Component webLogin() {
    return warning("login.done", command("/taerra logout"));
  }

  public static @NotNull Component discovered(final @NotNull String region) {
    return line("region.discovered", Component.text(region, GOLD));
  }

  public static @NotNull Component joinHint(final @NotNull String mapUrl) {
    final @NotNull Component mod = link("https://download.taerra.dev", tr("join_hint.mod"));
    return mapUrl.isEmpty()
        ? info("join_hint.mod_only", mod)
        : info("join_hint.text", link(mapUrl, tr("login.open")), mod);
  }

  public static @NotNull TranslatableComponent tr(
      final @NotNull String key, final @NotNull ComponentLike... args) {
    return Component.translatable("taerra." + key, args);
  }

  public static @NotNull Component success(
      final @NotNull String key, final @NotNull ComponentLike... args) {
    return line(key, args);
  }

  public static @NotNull Component info(
      final @NotNull String key, final @NotNull ComponentLike... args) {
    return line(key, args);
  }

  public static @NotNull Component warning(
      final @NotNull String key, final @NotNull ComponentLike... args) {
    return line(key, args);
  }

  public static @NotNull Component error(
      final @NotNull String key, final @NotNull ComponentLike... args) {
    return line(key, args);
  }

  private static @NotNull Component line(
      final @NotNull String key, final @NotNull ComponentLike... args) {
    return prefixed(tr(key, args));
  }

  public static @NotNull Component value(final @NotNull Object value) {
    return Component.text(String.valueOf(value), VALUE);
  }

  public static @NotNull Component world(final @NotNull String worldName) {
    return Component.text(worldName, GREEN);
  }

  public static @NotNull Component copyable(final @NotNull String text) {
    return Component.text(text, VALUE)
        .hoverEvent(tr("click.copy").color(TEXT))
        .clickEvent(ClickEvent.copyToClipboard(text));
  }

  public static @NotNull Component link(
      final @NotNull String url, final @NotNull ComponentLike label) {
    return Component.text()
        .color(GOLD)
        .append(label)
        .hoverEvent(tr("click.open").color(TEXT))
        .clickEvent(ClickEvent.openUrl(url))
        .build();
  }

  public static @NotNull Component command(final @NotNull String command) {
    return Component.text(command, GOLD)
        .hoverEvent(tr("click.run", Component.text(command, GOLD)).color(TEXT))
        .clickEvent(ClickEvent.runCommand(command));
  }

  public static @NotNull Component button(
      final @NotNull String command, final @NotNull ComponentLike label) {
    return Component.text()
        .color(GOLD)
        .append(Component.text("["))
        .append(label)
        .append(Component.text("]"))
        .hoverEvent(tr("click.run", Component.text(command, GOLD)).color(TEXT))
        .clickEvent(ClickEvent.runCommand(command))
        .build();
  }

  public static @NotNull Component copyButton(
      final @NotNull String text, final @NotNull ComponentLike label) {
    return Component.text()
        .color(GOLD)
        .append(Component.text("["))
        .append(label)
        .append(Component.text("]"))
        .hoverEvent(tr("click.copy").color(TEXT))
        .clickEvent(ClickEvent.copyToClipboard(text))
        .build();
  }

  public static @NotNull Component suggest(
      final @NotNull String command, final @NotNull ComponentLike hover) {
    return Component.text(command, GOLD)
        .hoverEvent(
            Component.join(
                JoinConfiguration.newlines(),
                Component.text().color(TEXT).append(hover).build(),
                tr("click.suggest").color(MUTED)))
        .clickEvent(ClickEvent.suggestCommand(command + " "));
  }

  public static @NotNull Component header(final @NotNull ComponentLike title) {
    return prefixed(Component.text().color(VALUE).append(title).build());
  }

  public static @NotNull Component section(final @NotNull String key) {
    return tr(key).color(GOLD);
  }

  public static @NotNull Component row(
      final @NotNull String labelKey, final ComponentLike... parts) {
    return Component.text()
        .append(Component.text("  "))
        .append(tr(labelKey).color(MUTED))
        .append(Component.text("  "))
        .append(Component.text().color(TEXT).append(parts(parts)))
        .build();
  }

  public static @NotNull Component indent(final @NotNull ComponentLike... parts) {
    return Component.text()
        .append(Component.text("  "))
        .append(Component.text().color(TEXT).append(parts(parts)))
        .build();
  }

  public static @NotNull Component parts(final @NotNull ComponentLike... parts) {
    return Component.join(JoinConfiguration.separator(SEPARATOR), parts);
  }

  public static @NotNull Component bar(final double fraction) {
    final int filled = Formats.filled(fraction, BAR_WIDTH);
    return Component.text()
        .append(Component.text("━".repeat(filled), GREEN))
        .append(Component.text("━".repeat(BAR_WIDTH - filled), DIM))
        .build();
  }

  public static @NotNull Component lines(final @NotNull List<? extends ComponentLike> lines) {
    return Component.join(JoinConfiguration.newlines(), lines);
  }
}
