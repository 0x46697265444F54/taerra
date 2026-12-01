package net.aerulion.taerra.web.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WebLanguages {

  private static final @NotNull List<String> BUNDLED = List.of("en", "de");
  private static final @NotNull String DIRECTORY = "web/lang";
  private static final @NotNull String INDEX = "index.json";
  private static final @NotNull Pattern LOCALE_FILE =
      Pattern.compile("([a-z]{2,3}|[a-z]{5,8})\\.json");
  private static final @NotNull ObjectMapper MAPPER = new ObjectMapper();

  private WebLanguages() {}

  public static void install(final @NotNull Plugin plugin) {
    for (final String code : BUNDLED) {
      final String resource = DIRECTORY + "/" + code + ".json";
      if (!plugin.getDataFolder().toPath().resolve(resource).toFile().exists()) {
        plugin.saveResource(resource, false);
      }
    }
  }

  static byte @Nullable [] read(
      final @NotNull Path dataFolder,
      final @NotNull Logger logger,
      final @NotNull ClassLoader loader,
      final @NotNull String name,
      final @NotNull List<String> allowed)
      throws IOException {
    final Path directory = dataFolder.resolve(DIRECTORY);
    final boolean local =
        Files.isDirectory(directory.getParent(), LinkOption.NOFOLLOW_LINKS)
            && Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS);
    if (INDEX.equals(name)) {
      final var codes = new TreeSet<>(BUNDLED);
      if (local) {
        try (final var files = Files.list(directory)) {
          files.forEach(file -> {
            final var matcher = LOCALE_FILE.matcher(file.getFileName().toString());
            if (matcher.matches()
                && !codes.contains(matcher.group(1))
                && (allowed.isEmpty() || allowed.contains(matcher.group(1)))
                && overrides(file, logger) != null) {
              codes.add(matcher.group(1));
            }
          });
        }
      }
      if (!allowed.isEmpty()) {
        codes.retainAll(allowed);
      }
      return MAPPER.writeValueAsBytes(codes);
    }
    final var matcher = LOCALE_FILE.matcher(name);
    if (!matcher.matches()) {
      return null;
    }
    final String code = matcher.group(1);
    final boolean enabled = allowed.isEmpty() || allowed.contains(code);
    if (!enabled && !"en".equals(code)) {
      return null;
    }
    final boolean bundled = BUNDLED.contains(code);
    final JsonNode overrides = local && enabled ? overrides(directory.resolve(name), logger) : null;
    if (!bundled && overrides == null) {
      return null;
    }
    final ObjectNode translations;
    if (bundled) {
      try (final InputStream in = loader.getResourceAsStream(DIRECTORY + "/" + name)) {
        if (in == null) {
          return null;
        }
        translations = (ObjectNode) MAPPER.readTree(in);
      }
    } else {
      translations = MAPPER.createObjectNode();
    }
    if (overrides != null) {
      overrides
          .properties()
          .forEach(entry -> {
            if (entry.getValue().isTextual()) {
              translations.set(entry.getKey(), entry.getValue());
            }
          });
    }
    return MAPPER.writeValueAsBytes(translations);
  }

  private static @Nullable JsonNode overrides(final Path file, final Logger logger) {
    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
      return null;
    }
    try (final InputStream in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
      final JsonNode overrides = MAPPER.readTree(in);
      if (overrides == null || !overrides.isObject()) {
        throw new IOException("Expected a JSON object");
      }
      return overrides;
    } catch (final IOException exception) {
      logger.warning(
          "Could not read " + DIRECTORY + "/" + file.getFileName() + ": " + exception.getMessage());
      return null;
    }
  }
}
