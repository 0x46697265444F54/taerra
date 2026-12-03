package net.aerulion.taerra.integration;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.domains.DefaultDomain;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionType;
import com.sk89q.worldguard.util.profile.cache.ProfileCache;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import net.aerulion.taerra.api.marker.Marker;
import net.aerulion.taerra.api.marker.MarkerLayer;
import net.aerulion.taerra.api.marker.MarkerRegistry;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.util.HexColors;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldGuardRegions {

  private static final long SYNC_INTERVAL_TICKS = 200L;
  private static final @NotNull String SETTINGS = "markers.worldguard.";
  private static final @NotNull Pattern CACHED_NAME_SUFFIX =
      Pattern.compile("(^|, )([^:,]+)\\*(?=, |$)");

  private static final int UNCLAIMED = 0x52A535;
  private static final int CLAIMED = 0xE34A4A;

  private WorldGuardRegions() {
    super();
  }

  public static @NotNull BukkitTask start(
      final @NotNull Plugin plugin,
      final @NotNull MarkerRegistry registry,
      final @NotNull TaerraConfig config,
      final boolean shownByDefault) {
    final @NotNull MarkerLayer layer =
        registry.layer(plugin, "worldguard", "WorldGuard Regions", shownByDefault);
    final @NotNull FileConfiguration file = plugin.getConfig();
    final @NotNull Options options =
        new Options(
            file.getString(SETTINGS + "region-prefix", "").toLowerCase(Locale.ROOT),
            file.getString(SETTINGS + "hover-label", "region").toLowerCase(Locale.ROOT),
            file.getBoolean(SETTINGS + "show-name-asterisks", true),
            color(file, "claimed", CLAIMED),
            color(file, "unclaimed", UNCLAIMED),
            WorldGuardCardTemplate.read(file.getConfigurationSection(SETTINGS + "card")),
            WorldGuardSearchTemplate.read(file.getConfigurationSection(SETTINGS + "search")));
    return Bukkit.getScheduler()
        .runTaskTimerAsynchronously(
            plugin, () -> layer.setAll(regions(config, options)), 20L, SYNC_INTERVAL_TICKS);
  }

  private static @NotNull List<Marker> regions(
      final @NotNull TaerraConfig config, final @NotNull Options options) {
    final @NotNull ProfileCache profiles = WorldGuard.getInstance().getProfileCache();
    final @NotNull List<Marker> markers = new ArrayList<>();
    for (final @NotNull World world : Bukkit.getWorlds()) {
      if (!config.worldEnabled(WorldKeys.id(world))) {
        continue;
      }
      final @Nullable RegionManager manager =
          WorldGuard.getInstance()
              .getPlatform()
              .getRegionContainer()
              .get(BukkitAdapter.adapt(world));
      if (manager == null) {
        continue;
      }
      for (final @NotNull ProtectedRegion region : manager.getRegions().values()) {
        if (region.getType() != RegionType.GLOBAL
            && region.getId().startsWith(options.regionPrefix())) {
          markers.add(marker(world, region, profiles, options));
        }
      }
    }
    return markers;
  }

  private static @NotNull Marker marker(
      final @NotNull World world,
      final @NotNull ProtectedRegion region,
      final @NotNull ProfileCache profiles,
      final @NotNull Options options) {
    final @NotNull BlockVector3 min = region.getMinimumPoint();
    final @NotNull BlockVector3 max = region.getMaximumPoint();
    final @NotNull String id = WorldKeys.id(world) + "/" + region.getId();
    final @NotNull List<Vector> outline =
        region.getType() == RegionType.CUBOID
            ? List.of(
                new Vector(min.x(), 0, min.z()),
                new Vector(max.x() + 1, 0, min.z()),
                new Vector(max.x() + 1, 0, max.z() + 1),
                new Vector(min.x(), 0, max.z() + 1))
            : region.getPoints().stream()
                .map((BlockVector2 point) -> new Vector(point.x() + .5, 0, point.z() + .5))
                .toList();

    final @NotNull DefaultDomain ownerDomain = region.getOwners();
    final @NotNull DefaultDomain memberDomain = region.getMembers();
    final @NotNull String owners = names(ownerDomain, profiles, options.showNameAsterisks());
    final @Nullable String hover =
        switch (options.hoverLabel()) {
          case "owners" -> owners.isEmpty() ? null : owners;
          case "none" -> "";
          default -> null;
        };
    final @NotNull Map<String, String> values =
        Map.of(
            "region", region.getId(),
            "owners", owners,
            "members", names(memberDomain, profiles, options.showNameAsterisks()),
            "priority", Integer.toString(region.getPriority()),
            "world", world.getName());
    return Marker.polygon(id, world.getKey(), outline, min.y(), max.y() + 1, region.getId())
        .withColor(
            ownerDomain.size() + memberDomain.size() > 0 ? options.claimed() : options.unclaimed())
        .withHoverLabel(hover)
        .withCard(options.card().render(values))
        .withSearch(options.search().render(values));
  }

  private static @NotNull Color color(
      final @NotNull FileConfiguration file, final @NotNull String key, final int fallback) {
    return Color.fromRGB(
        HexColors.parseRgb(file.getString(SETTINGS + "colors." + key)).orElse(fallback));
  }

  private static @NotNull String names(
      final @NotNull DefaultDomain domain,
      final @NotNull ProfileCache profiles,
      final boolean showNameAsterisks) {
    if (showNameAsterisks) {
      return domain.toUserFriendlyString(profiles);
    }
    // WorldGuard appends an asterisk to cached player names resolved from UUIDs.
    final @NotNull String players =
        CACHED_NAME_SUFFIX.matcher(domain.toPlayersString(profiles)).replaceAll("$1$2");
    final @NotNull String groups = domain.toGroupsString();
    if (players.isEmpty()) {
      return groups;
    }
    return groups.isEmpty() ? players : players + "; " + groups;
  }

  private record Options(
      @NotNull String regionPrefix,
      @NotNull String hoverLabel,
      boolean showNameAsterisks,
      @NotNull Color claimed,
      @NotNull Color unclaimed,
      @NotNull WorldGuardCardTemplate card,
      @NotNull WorldGuardSearchTemplate search) {}
}
