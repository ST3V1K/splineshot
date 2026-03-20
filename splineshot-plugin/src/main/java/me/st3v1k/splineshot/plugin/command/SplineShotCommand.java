package me.st3v1k.splineshot.plugin.command;

import me.st3v1k.splineshot.api.builder.CinematicBuilder;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import me.st3v1k.splineshot.plugin.visualizer.PathVisualizer;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.CommandDescription;
import org.incendo.cloud.annotations.Permission;
import org.incendo.cloud.annotations.suggestion.Suggestions;
import org.incendo.cloud.context.CommandContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SplineShotCommand {

    private final SplineShotPlugin plugin = SplineShotPlugin.getInstance();
    /** Tracks active path visualizations keyed by player UUID. */
    private final Map<UUID, PathVisualizer> visualizers = new HashMap<>();

    @Suggestions("cinematic-ids")
    public List<String> suggestCinematicIds(CommandContext<CommandSender> ctx, String input) {
        return List.copyOf(plugin.getCinematicStorage().list());
    }

    @Command("splineshot|ss|cam")
    @CommandDescription("SplineShot main command")
    @Permission("splineshot.use")
    public void onRoot(CommandSender sender) {
        onHelp(sender);
    }

    @Command("splineshot|ss|cam help")
    @CommandDescription("Show SplineShot help")
    @Permission("splineshot.use")
    public void onHelp(CommandSender sender) {
        sender.sendMessage(plugin.getMessageParser().getPrefix());
        sender.sendMessage("  /splineshot play <id>");
        sender.sendMessage("  /splineshot stop");
        sender.sendMessage("  /splineshot create <id>");
        sender.sendMessage("  /splineshot delete <id>");
        sender.sendMessage("  /splineshot addkeyframe <id>");
        sender.sendMessage("  /splineshot visualize <id>");
        sender.sendMessage("  /splineshot stopvisualize");
        sender.sendMessage("  /splineshot list");
        sender.sendMessage("  /splineshot reload");
    }

    @Command("splineshot|ss|cam visualize <id>")
    @CommandDescription("Visualize a cinematic's keyframes and spline path with particles (10 s)")
    @Permission("splineshot.use")
    public void onVisualize(Player sender,
                            @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(path -> {
            if (path.getKeyframes().isEmpty()) {
                sender.sendMessage(plugin.getMessageParser().parse(
                        "visualizer.no-keyframes", Map.of("id", id)));
                return;
            }

            // Cancel any existing visualizer for this player before starting a new one
            UUID uuid = sender.getUniqueId();
            PathVisualizer existing = visualizers.remove(uuid);
            if (existing != null) existing.stop();

            PathVisualizer viz = new PathVisualizer(plugin, sender, path);
            visualizers.put(uuid, viz);
            viz.start();

            sender.sendMessage(plugin.getMessageParser().parse(
                    "visualizer.started", Map.of("id", id)));
        }, () -> sender.sendMessage(
                plugin.getMessageParser().parse("cinematic.not-found", Map.of("id", id))));
    }

    @Command("splineshot|ss|cam stopvisualize")
    @CommandDescription("Stop an active path visualization")
    @Permission("splineshot.use")
    public void onStopVisualize(Player sender) {
        PathVisualizer viz = visualizers.remove(sender.getUniqueId());
        if (viz == null || !viz.isRunning()) {
            sender.sendMessage(plugin.getMessageParser().parse("visualizer.not-running"));
            return;
        }
        viz.stop();
        sender.sendMessage(plugin.getMessageParser().parse("visualizer.stopped"));
    }

    @Command("splineshot|ss|cam play <id>")
    @CommandDescription("Play a cinematic for yourself")
    @Permission("splineshot.use")
    public void onPlay(Player sender, @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        if (plugin.getCinematicManager().isPlaying(sender)) {
            sender.sendMessage(plugin.getMessageParser().parse("cinematic.already-playing"));
            return;
        }
        if (plugin.getCinematicStorage().load(id).isEmpty()) {
            sender.sendMessage(plugin.getMessageParser().parse("cinematic.not-found", Map.of("id", id)));
            return;
        }
        plugin.getCinematicManager().play(sender, id);
        sender.sendMessage(plugin.getMessageParser().parse("cinematic.started", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam stop")
    @CommandDescription("Stop the currently playing cinematic")
    @Permission("splineshot.use")
    public void onStop(Player sender) {
        if (!plugin.getCinematicManager().isPlaying(sender)) {
            sender.sendMessage(plugin.getMessageParser().parse("cinematic.not-playing"));
            return;
        }
        plugin.getCinematicManager().stop(sender);
        sender.sendMessage(plugin.getMessageParser().parse("cinematic.stopped"));
    }

    @Command("splineshot|ss|cam create <id>")
    @CommandDescription("Create a new empty cinematic")
    @Permission("splineshot.admin")
    public void onCreate(CommandSender sender, @Argument("id") String id) {
        if (plugin.getCinematicStorage().load(id).isPresent()) {
            sender.sendMessage(plugin.getMessageParser().parse("cinematic.already-exists", Map.of("id", id)));
            return;
        }
        CameraPath empty = new CinematicBuilder()
                .interpolator(plugin.getConfigManager().createDefaultInterpolator())
                .duration(plugin.getConfigManager().getDefaultDuration())
                .closeLoop(plugin.getConfigManager().isDefaultCloseLoop())
                .loop(plugin.getConfigManager().isDefaultLoop())
                .build();
        plugin.getCinematicStorage().save(id, empty);
        sender.sendMessage(plugin.getMessageParser().parse("cinematic.created", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam delete <id>")
    @CommandDescription("Delete an existing cinematic")
    @Permission("splineshot.admin")
    public void onDelete(CommandSender sender,
                         @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        if (!plugin.getCinematicStorage().delete(id)) {
            sender.sendMessage(plugin.getMessageParser().parse("cinematic.not-found", Map.of("id", id)));
            return;
        }
        sender.sendMessage(plugin.getMessageParser().parse("cinematic.deleted", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam addkeyframe <id>")
    @CommandDescription("Add a keyframe at your current position to a cinematic")
    @Permission("splineshot.admin")
    public void onAddKeyframe(Player sender,
                              @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            Location location = sender.getEyeLocation();
            float rawYaw = location.getYaw();

            // Normalize yaw so it takes the shortest arc from the previous keyframe.
            // Without this, a path from yaw=170 to yaw=-170 interpolates 340° the
            // wrong way instead of 20° the short way.
            List<Keyframe> prev = existing.getKeyframes();
            float normalizedYaw = rawYaw;
            if (!prev.isEmpty()) {
                float lastYaw = prev.getLast().yaw();
                float delta = rawYaw - lastYaw;
                // Wrap delta to [-180, 180]
                while (delta > 180f) delta -= 360f;
                while (delta < -180f) delta += 360f;
                normalizedYaw = lastYaw + delta;
            }

            Keyframe kf = new Keyframe(
                    location.getX(),
                    location.getY(),
                    location.getZ(),
                    normalizedYaw,
                    location.getPitch(),
                    0L
            );
            // Rebuild path with the new keyframe appended
            CinematicBuilder builder = new CinematicBuilder()
                    .interpolator(existing.getInterpolator())
                    .duration(existing.getDurationTicks())
                    .closeLoop(existing.isCloseLoop())
                    .loop(existing.isLoop());
            existing.getKeyframes().forEach(builder::addKeyframe);
            builder.addKeyframe(kf);
            plugin.getCinematicStorage().save(id, builder.build());
            sender.sendMessage(plugin.getMessageParser().parse("keyframe.added"));
        }, () -> sender.sendMessage(
                plugin.getMessageParser().parse("cinematic.not-found", Map.of("id", id))));
    }

    @Command("splineshot|ss|cam list")
    @CommandDescription("List all cinematics")
    @Permission("splineshot.use")
    public void onList(CommandSender sender) {
        var ids = plugin.getCinematicStorage().list();
        if (ids.isEmpty()) {
            sender.sendMessage(plugin.getMessageParser().parse("cinematic.none"));
            return;
        }
        sender.sendMessage(plugin.getMessageParser().getPrefix());
        ids.forEach(id -> sender.sendMessage("  - " + id));
    }

    @Command("splineshot|ss|cam reload")
    @CommandDescription("Reload SplineShot configuration")
    @Permission("splineshot.admin")
    public void onReload(CommandSender sender) {
        plugin.getConfigManager().reload();
        plugin.getMessageParser().reload();
        plugin.getCinematicStorage().reload();
        sender.sendMessage(plugin.getMessageParser().parse("general.reload"));
    }
}