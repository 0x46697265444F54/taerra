package net.aerulion.taerra.web.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.eclipse.jetty.http.MimeTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class StaticFileFilter extends HttpFilter {

  private static final @NotNull String CUSTOM_CSS = "/css/custom.css";

  private final transient @NotNull ClassLoader loader;
  private final transient @NotNull Path dataFolder;
  private final transient @NotNull Logger logger;
  private final transient @NotNull Supplier<List<String>> languages;
  private final transient @NotNull Map<String, StaticFile> files = new ConcurrentHashMap<>();

  StaticFileFilter(
      final @NotNull ClassLoader loader,
      final @NotNull Path dataFolder,
      final @NotNull Logger logger,
      final @NotNull Supplier<List<String>> languages) {
    super();
    this.loader = loader;
    this.dataFolder = dataFolder;
    this.logger = logger;
    this.languages = languages;
  }

  static @Nullable String hash(final byte @NotNull [] bytes) {
    try {
      final byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
      return "W/\"" + HexFormat.of().formatHex(Arrays.copyOf(digest, 16)) + "\"";
    } catch (final NoSuchAlgorithmException e) {
      return null;
    }
  }

  @Override
  protected void doFilter(
      final @NotNull HttpServletRequest request,
      final @NotNull HttpServletResponse response,
      final @NotNull FilterChain chain)
      throws IOException, ServletException {
    final @NotNull String method = request.getMethod();
    final @Nullable StaticFile file =
        "GET".equals(method) || "HEAD".equals(method) ? file(request.getRequestURI()) : null;
    if (file == null) {
      chain.doFilter(request, response);
      return;
    }
    response.setHeader("Cache-Control", "no-cache");
    if (file.etag() != null) {
      response.setHeader("ETag", file.etag());
      if (file.etag().equals(request.getHeader("If-None-Match"))) {
        response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
        return;
      }
    }
    response.setContentType(file.type());
    response.setContentLength(file.bytes().length);
    if ("GET".equals(method)) {
      response.getOutputStream().write(file.bytes());
    }
  }

  @Nullable
  StaticFile file(final @NotNull String path) {
    if (path.startsWith("/api/")
        || path.endsWith("/")
        || path.contains("..")
        || path.contains("//")
        || path.contains("\\")) {
      return null;
    }
    final @Nullable String type = MimeTypes.DEFAULTS.getMimeByExtension(path);
    if (type == null) {
      return null;
    }
    if (path.startsWith("/lang/")) {
      try {
        final byte @Nullable [] bytes =
            WebLanguages.read(
                this.dataFolder,
                this.logger,
                this.loader,
                path.substring("/lang/".length()),
                this.languages.get());
        return bytes == null ? null : new StaticFile(bytes, type, hash(bytes));
      } catch (final IOException e) {
        return null;
      }
    }
    if (CUSTOM_CSS.equals(path)) {
      return load(path, type);
    }
    return this.files.computeIfAbsent(path, key -> load(key, type));
  }

  private @Nullable StaticFile load(final @NotNull String path, final @NotNull String type) {
    try (final @Nullable InputStream in = this.loader.getResourceAsStream("web" + path)) {
      if (in == null) {
        return null;
      }
      final byte[] bundled = in.readAllBytes();
      final byte[] bytes = CUSTOM_CSS.equals(path) ? customCss(bundled) : bundled;
      return new StaticFile(
          bytes, type.startsWith("text/") ? type + ";charset=utf-8" : type, hash(bytes));
    } catch (final IOException e) {
      return null;
    }
  }

  private byte @NotNull [] customCss(final byte @NotNull [] bundled) {
    final Path web = this.dataFolder.resolve("web");
    final Path css = web.resolve("css");
    final Path override = css.resolve("custom.css");
    if (!Files.isDirectory(web, LinkOption.NOFOLLOW_LINKS)
        || !Files.isDirectory(css, LinkOption.NOFOLLOW_LINKS)
        || !Files.isRegularFile(override, LinkOption.NOFOLLOW_LINKS)) {
      return bundled;
    }
    try (final InputStream in = Files.newInputStream(override, LinkOption.NOFOLLOW_LINKS)) {
      return in.readAllBytes();
    } catch (final IOException exception) {
      this.logger.warning("Could not read web/css/custom.css: " + exception.getMessage());
      return bundled;
    }
  }

  record StaticFile(byte @NotNull [] bytes, @NotNull String type, @Nullable String etag) {}
}
