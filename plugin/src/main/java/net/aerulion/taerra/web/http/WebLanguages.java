package net.aerulion.taerra.web.http;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public final class WebLanguages {

  private static final @NotNull List<String> PATHS = List.of("/lang/en.json", "/lang/de.json");
  private static final @NotNull ObjectMapper MAPPER = new ObjectMapper();

  private WebLanguages() {}

  public static void install(final @NotNull Plugin plugin) {
    for (final String path : PATHS) {
      final String resource = "web" + path;
      if (!plugin.getDataFolder().toPath().resolve(resource).toFile().exists()) {
        plugin.saveResource(resource, false);
      }
    }
  }

  static byte @NotNull [] merge(
      final @NotNull Path dataFolder,
      final @NotNull Logger logger,
      final @NotNull String path,
      final byte @NotNull [] bundled) {
    if (!PATHS.contains(path)) {
      return bundled;
    }
    final Path file = dataFolder.resolve("web" + path);
    if (!Files.exists(file)) {
      return bundled;
    }
    try {
      final ObjectNode defaults = (ObjectNode) MAPPER.readTree(bundled);
      final JsonNode overrides = MAPPER.readTree(file.toFile());
      if (overrides == null || !overrides.isObject()) {
        throw new IOException("Expected a JSON object");
      }
      overrides
          .properties()
          .forEach(entry -> {
            if (entry.getValue().isTextual()) {
              defaults.set(entry.getKey(), entry.getValue());
            }
          });
      return MAPPER.writeValueAsBytes(defaults);
    } catch (final IOException exception) {
      logger.warning("Using bundled web translations for " + path + ": " + exception.getMessage());
      return bundled;
    }
  }
}
