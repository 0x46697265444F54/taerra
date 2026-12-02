package net.aerulion.taerra.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MessagesTest {

  @TempDir Path dataFolder;

  private static @NotNull String render(
      final @NotNull Component component, final @NotNull Locale locale) {
    return PlainTextComponentSerializer.plainText()
        .serialize(GlobalTranslator.render(component, locale));
  }

  @Test
  @DisplayName("every language has exactly the same messages")
  void languagesMatch() throws IOException {
    final ObjectMapper mapper = new ObjectMapper();
    final TypeReference<Map<String, String>> type = new TypeReference<>() {};
    try (final InputStream english = MessagesTest.class.getResourceAsStream("/lang/en.json");
        final InputStream german = MessagesTest.class.getResourceAsStream("/lang/de.json")) {
      assertEquals(
          mapper.readValue(english, type).keySet(), mapper.readValue(german, type).keySet());
    }
  }

  @Test
  @DisplayName("players see messages in their client language, falling back to English")
  void translatesPerLocale() throws IOException {
    final @NotNull Translator translations =
        Messages.registerTranslations(this.dataFolder, Logger.getAnonymousLogger());
    try {
      final @NotNull Component message = Messages.tr("waypoint.unknown", Messages.value("Home"));
      assertEquals("Es gibt keinen Wegpunkt namens Home.", render(message, Locale.GERMANY));
      assertEquals("No waypoint called Home.", render(message, Locale.FRANCE));
      final Component styled = Messages.tr("login.unknown_code", Messages.value("<red>code</red>"));
      assertEquals(NamedTextColor.RED, GlobalTranslator.render(styled, Locale.US).color());
      assertEquals(
          "No browser is waiting for <red>code</red>. Open the login menu on the map for a new"
              + " code, each works for 5 minutes.",
          render(styled, Locale.US));
      assertEquals(
          "Open the map to log in. The link works once within 5 minutes, don't share it.",
          render(
              Messages.tr(
                  "login.link", Messages.link("https://example.com", Messages.tr("login.open"))),
              Locale.US));
      assertEquals(
          "Home isn't on the map. Turn it on with /taerra first.",
          render(
              Messages.tr(
                  "render.world_disabled", Messages.value("Home"), Messages.value("/taerra")),
              Locale.US));
      assertEquals(
          java.util.List.of("Last Death", "Letzter Tod"),
          Messages.plainInEveryLocale("taerra.waypoint.death"));
    } finally {
      GlobalTranslator.translator().removeSource(translations);
    }
  }
}
