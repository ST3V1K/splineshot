package me.st3v1k.splineshot.plugin.command;

import me.st3v1k.splineshot.action.CommandAction;
import me.st3v1k.splineshot.action.KeyframeAction;
import me.st3v1k.splineshot.action.SoundAction;
import me.st3v1k.splineshot.action.TitleAction;
import me.st3v1k.splineshot.api.builder.CinematicBuilder;
import me.st3v1k.splineshot.easing.EasingFunction;
import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import me.st3v1k.splineshot.plugin.trigger.AbstractTrigger;
import me.st3v1k.splineshot.plugin.trigger.BlockInteractTrigger;
import me.st3v1k.splineshot.plugin.trigger.CommandTrigger;
import me.st3v1k.splineshot.plugin.trigger.RegionEnterTrigger;
import me.st3v1k.splineshot.plugin.visualizer.PathVisualizer;
import me.st3v1k.splineshot.subtitle.SubtitleEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.CommandDescription;
import org.incendo.cloud.annotations.Permission;
import org.incendo.cloud.annotations.suggestion.Suggestions;
import org.incendo.cloud.context.CommandContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SplineShotCommand {

    /** Cinematic-level config option names. */
    private static final Set<String> OPTIONS = Set.of(
            "interpolation", "duration", "show-players", "show-cinematic-player",
            "show-npc-to-others", "close-loop", "loop"
    );

    /** Per-keyframe settable option names. */
    private static final Set<String> KEYFRAME_OPTIONS = Set.of(
            "x", "y", "z", "yaw", "pitch",
            "position", "rotation", "transform",
            "tick", "interpolation", "easing", "show-players", "show-cinematic-player"
    );

    /** Options that require a Player sender (accept "here" or numeric coords). */
    private static final Set<String> PLAYER_REQUIRED_OPTIONS = Set.of(
            "x", "y", "z", "yaw", "pitch", "position", "rotation", "transform"
    );

    private final SplineShotPlugin plugin = SplineShotPlugin.getInstance();
    /** Tracks active path visualizations keyed by player UUID. */
    private final Map<UUID, PathVisualizer> visualizers = new HashMap<>();

    // ── Suggestions ─────────────────────────────────────────────────────────────

    @Suggestions("cinematic-ids")
    public List<String> suggestCinematicIds(CommandContext<CommandSender> ctx, String input) {
        return List.copyOf(plugin.getCinematicStorage().list());
    }

    @Suggestions("trigger-ids")
    public List<String> suggestTriggerIds(CommandContext<CommandSender> ctx, String input) {
        return List.copyOf(plugin.getTriggerRegistry().ids());
    }

    @Suggestions("cinematic-options")
    public List<String> suggestOptions(CommandContext<CommandSender> ctx, String input) {
        return List.copyOf(OPTIONS);
    }

    @Suggestions("cinematic-option-values")
    public List<String> suggestOptionValues(CommandContext<CommandSender> ctx, String input) {
        String option = ctx.getOrDefault("option", "");
        return switch (option) {
            case "interpolation" -> List.of("CATMULL_ROM", "BEZIER", "HERMITE", "LINEAR");
            case "duration" -> List.of("100", "200", "400");
            case "show-players", "show-cinematic-player", "show-npc-to-others", "close-loop", "loop" ->
                    List.of("true", "false");
            default -> List.of();
        };
    }

    @Suggestions("keyframe-options")
    public List<String> suggestKeyframeOptions(CommandContext<CommandSender> ctx, String input) {
        return List.copyOf(KEYFRAME_OPTIONS);
    }

    @Suggestions("keyframe-option-values")
    public List<String> suggestKeyframeOptionValues(CommandContext<CommandSender> ctx, String input) {
        String option = ctx.getOrDefault("option", "");
        return switch (option) {
            case "interpolation" -> List.of("CATMULL_ROM", "BEZIER", "HERMITE", "LINEAR", "inherit");
            case "easing" -> List.of("NONE", "EASE_IN", "EASE_OUT", "EASE_IN_OUT", "EASE_IN_OUT_SMOOTH", "inherit");
            case "tick" -> List.of("20", "50", "100");
            case "x", "y", "z", "yaw", "pitch" -> List.of("here");
            case "position", "rotation", "transform" -> List.of("here");
            case "show-players", "show-cinematic-player" -> List.of("true", "false", "inherit");
            default -> List.of();
        };
    }

    // ── Root / help ──────────────────────────────────────────────────────────────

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
        plugin.sendMessage(sender, plugin.getMessageParser().getPrefix());
        sender.sendMessage("  /splineshot play <id>");
        sender.sendMessage("  /splineshot play <id> <player>");
        sender.sendMessage("  /splineshot play <id> <player> <speed>");
        sender.sendMessage("  /splineshot stop");
        sender.sendMessage("  /splineshot stop <player>");
        sender.sendMessage("  /splineshot create <id>");
        sender.sendMessage("  /splineshot delete <id>");
        sender.sendMessage("  /splineshot addkeyframe <id>");
        sender.sendMessage("  /splineshot removekeyframe <id> <index>");
        sender.sendMessage("  /splineshot keyframes <id>");
        sender.sendMessage("  /splineshot setkeyframe <id> <index> <option> <value>");
        sender.sendMessage("  /splineshot addaction command|sound|title <id> <index> <value>");
        sender.sendMessage("  /splineshot removeaction <id> <index> <actionIndex>");
        sender.sendMessage("  /splineshot subtitles <id>");
        sender.sendMessage("  /splineshot addsubtitle <id> <tick> <text>");
        sender.sendMessage("  /splineshot removesubtitle <id> <index>");
        sender.sendMessage("  /splineshot info <id>");
        sender.sendMessage("  /splineshot set <id> <option> <value>");
        sender.sendMessage("  /splineshot visualize <id>");
        sender.sendMessage("  /splineshot stopvisualize");
        sender.sendMessage("  /splineshot list");
        sender.sendMessage("  /splineshot triggers");
        sender.sendMessage("  /splineshot trigger <triggerId> <player>");
        sender.sendMessage("  /splineshot reload");
    }

    // ── Playback ────────────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam play <id>")
    @CommandDescription("Play a cinematic for yourself")
    @Permission("splineshot.use")
    public void onPlay(Player sender, @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        if (plugin.getCinematicManager().isPlaying(sender)) {
            plugin.getMessageParser().send(sender, "cinematic.already-playing");
            return;
        }
        if (plugin.getCinematicStorage().load(id).isEmpty()) {
            plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id));
            return;
        }
        plugin.getCinematicManager().play(sender, id);
        plugin.getMessageParser().send(sender, "cinematic.started", Map.of("id", id));
    }

    @Command("splineshot|ss|cam play <id> <player> <speed>")
    @CommandDescription("Play a cinematic for another player at a custom speed")
    @Permission("splineshot.admin")
    public void onPlayForSpeed(CommandSender sender,
                               @Argument(value = "id", suggestions = "cinematic-ids") String id,
                               @Argument("player") Player target,
                               @Argument("speed") double speed) {
        if (speed <= 0) {
            plugin.getMessageParser().send(sender, "cinematic.invalid-speed");
            return;
        }
        if (plugin.getCinematicManager().isPlaying(target)) {
            plugin.getMessageParser().send(sender, "cinematic.already-playing-other",
                    Map.of("player", target.getName()));
            return;
        }
        if (plugin.getCinematicStorage().load(id).isEmpty()) {
            plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id));
            return;
        }
        plugin.getCinematicManager().play(target, id, speed);
        plugin.getMessageParser().send(sender, "cinematic.started-for",
                Map.of("id", id, "player", target.getName()));
        plugin.getMessageParser().send(target, "cinematic.started", Map.of("id", id));
    }

    public void onStop(Player sender) {
        if (!plugin.getCinematicManager().isPlaying(sender)) {
            plugin.getMessageParser().send(sender, "cinematic.not-playing");
            return;
        }
        plugin.getCinematicManager().stop(sender);
        plugin.getMessageParser().send(sender, "cinematic.stopped");
    }

    @Command("splineshot|ss|cam play <id> <player>")
    @CommandDescription("Play a cinematic for another player")
    @Permission("splineshot.admin")
    public void onPlayFor(CommandSender sender,
                          @Argument(value = "id", suggestions = "cinematic-ids") String id,
                          @Argument("player") Player target) {
        if (plugin.getCinematicManager().isPlaying(target)) {
            plugin.getMessageParser().send(sender, "cinematic.already-playing-other",
                    Map.of("player", target.getName()));
            return;
        }
        if (plugin.getCinematicStorage().load(id).isEmpty()) {
            plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id));
            return;
        }
        plugin.getCinematicManager().play(target, id);
        plugin.getMessageParser().send(sender, "cinematic.started-for",
                Map.of("id", id, "player", target.getName()));
        plugin.getMessageParser().send(target, "cinematic.started", Map.of("id", id));
    }

    @Command("splineshot|ss|cam stop <player>")
    @CommandDescription("Stop the cinematic playing for another player")
    @Permission("splineshot.admin")
    public void onStopFor(CommandSender sender, @Argument("player") Player target) {
        if (!plugin.getCinematicManager().isPlaying(target)) {
            plugin.getMessageParser().send(sender, "cinematic.not-playing-other",
                    Map.of("player", target.getName()));
            return;
        }
        plugin.getCinematicManager().stop(target);
        plugin.getMessageParser().send(sender, "cinematic.stopped-for",
                Map.of("player", target.getName()));
        plugin.getMessageParser().send(target, "cinematic.stopped");
    }

    // ── CRUD ─────────────────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam create <id>")
    @CommandDescription("Create a new empty cinematic")
    @Permission("splineshot.admin")
    public void onCreate(CommandSender sender, @Argument("id") String id) {
        if (plugin.getCinematicStorage().load(id).isPresent()) {
            plugin.getMessageParser().send(sender, "cinematic.already-exists", Map.of("id", id));
            return;
        }
        CameraPath empty = new CinematicBuilder()
                .interpolator(plugin.getConfigManager().createDefaultInterpolator())
                .duration(plugin.getConfigManager().getDefaultDuration())
                .showPlayers(plugin.getConfigManager().isDefaultShowPlayers())
                .showCinematicPlayer(plugin.getConfigManager().isDefaultShowCinematicPlayer())
                .showNpcToOthers(plugin.getConfigManager().isDefaultShowNpcToOthers())
                .closeLoop(plugin.getConfigManager().isDefaultCloseLoop())
                .loop(plugin.getConfigManager().isDefaultLoop())
                .build();
        plugin.getCinematicStorage().save(id, empty);
        plugin.getMessageParser().send(sender, "cinematic.created", Map.of("id", id));
    }

    @Command("splineshot|ss|cam delete <id>")
    @CommandDescription("Delete an existing cinematic")
    @Permission("splineshot.admin")
    public void onDelete(CommandSender sender,
                         @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        if (!plugin.getCinematicStorage().delete(id)) {
            plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id));
            return;
        }
        plugin.getMessageParser().send(sender, "cinematic.deleted", Map.of("id", id));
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
            List<Keyframe> prev = existing.getKeyframes();
            float normalizedYaw = rawYaw;
            if (!prev.isEmpty()) {
                float lastYaw = prev.getLast().yaw();
                float delta = rawYaw - lastYaw;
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

            plugin.getCinematicStorage().save(id, copyWith(existing).addKeyframe(kf).build());
            plugin.getMessageParser().send(sender, "keyframe.added");
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam removekeyframe <id> <index>")
    @CommandDescription("Remove a keyframe from a cinematic by index")
    @Permission("splineshot.admin")
    public void onRemoveKeyframe(CommandSender sender,
                                 @Argument(value = "id", suggestions = "cinematic-ids") String id,
                                 @Argument("index") int index) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            List<Keyframe> kfs = existing.getKeyframes();
            if (index < 0 || index >= kfs.size()) {
                plugin.getMessageParser().send(sender, "keyframe.out-of-range",
                        Map.of("index", String.valueOf(index),
                                "max", String.valueOf(Math.max(0, kfs.size() - 1))));
                return;
            }
            List<Keyframe> newKfs = new ArrayList<>(kfs);
            newKfs.remove(index);
            CinematicBuilder freshBuilder = new CinematicBuilder()
                    .interpolator(existing.getInterpolator())
                    .duration(existing.getDurationTicks())
                    .showPlayers(existing.isShowPlayers())
                    .showCinematicPlayer(existing.isShowCinematicPlayer())
                    .showNpcToOthers(existing.isShowNpcToOthers())
                    .closeLoop(existing.isCloseLoop())
                    .loop(existing.isLoop());
            newKfs.forEach(freshBuilder::addKeyframe);
            plugin.getCinematicStorage().save(id, freshBuilder.build());
            plugin.getMessageParser().send(sender, "keyframe.removed",
                    Map.of("index", String.valueOf(index)));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    // ── Keyframe list / set ───────────────────────────────────────────────────────

    @Command("splineshot|ss|cam keyframes <id>")
    @CommandDescription("List all keyframes in a cinematic with their overrides")
    @Permission("splineshot.use")
    public void onKeyframes(CommandSender sender,
                            @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(path -> {
            List<Keyframe> kfs = path.getKeyframes();
            if (kfs.isEmpty()) {
                plugin.getMessageParser().send(sender, "keyframe.none");
                return;
            }
            plugin.sendMessage(sender, Component.text()
                    .append(plugin.getMessageParser().getPrefix())
                    .append(Component.text(id + " — " + kfs.size() + " keyframe(s)",
                            NamedTextColor.YELLOW))
                    .build());
            for (int i = 0; i < kfs.size(); i++) {
                Keyframe kf = kfs.get(i);
                var line = Component.text()
                        .append(Component.text("  #" + i + " ", NamedTextColor.GOLD))
                        .append(Component.text(
                                String.format("x=%.1f y=%.1f z=%.1f yaw=%.1f pitch=%.1f",
                                        kf.x(), kf.y(), kf.z(), kf.yaw(), kf.pitch()),
                                NamedTextColor.WHITE));
                if (path.hasCustomTiming()) {
                    line.append(Component.text("  tick=" + kf.tickOffset(), NamedTextColor.AQUA));
                }
                if (kf.interpolation() != null) {
                    line.append(Component.text(
                            "  interp=" + kf.interpolation().getName(),
                            NamedTextColor.GREEN));
                }
                if (kf.easing() != null) {
                    line.append(Component.text("  easing=" + kf.easing().name(), NamedTextColor.LIGHT_PURPLE));
                }
                if (kf.showPlayers() != null) {
                    line.append(Component.text("  show-players=" + kf.showPlayers(), NamedTextColor.YELLOW));
                }
                if (kf.showCinematicPlayer() != null) {
                    line.append(Component.text("  show-cinematic-player=" + kf.showCinematicPlayer(),
                            NamedTextColor.YELLOW));
                }
                plugin.sendMessage(sender, line.build());
            }
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam setkeyframe <id> <index> <option> <value>")
    @CommandDescription("Set a per-keyframe option (x, y, z, yaw, pitch, tick, interpolation, show-players, show-cinematic-player). Use 'here' for position/rotation to use your current location.")
    @Permission("splineshot.admin")
    public void onSetKeyframe(CommandSender sender,
                              @Argument(value = "id", suggestions = "cinematic-ids") String id,
                              @Argument("index") int index,
                              @Argument(value = "option", suggestions = "keyframe-options") String option,
                              @Argument(value = "value", suggestions = "keyframe-option-values") String value) {

        if (!KEYFRAME_OPTIONS.contains(option.toLowerCase())) {
            plugin.getMessageParser().send(sender, "keyframe.set-invalid-option",
                    Map.of("option", option));
            return;
        }

        boolean isPlayerOption = PLAYER_REQUIRED_OPTIONS.contains(option.toLowerCase());
        if (isPlayerOption && !(sender instanceof Player)) {
            plugin.getMessageParser().send(sender, "general.player-only");
            return;
        }
        boolean isBulkOption = Set.of("position", "rotation", "transform").contains(option.toLowerCase());
        if (isBulkOption && !value.equalsIgnoreCase("here")) {
            plugin.getMessageParser().send(sender, "keyframe.set-invalid-value",
                    Map.of("option", option, "value", value,
                            "reason", "use 'here' to snap to your current location"));
            return;
        }

        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            List<Keyframe> kfs = existing.getKeyframes();
            if (index < 0 || index >= kfs.size()) {
                plugin.getMessageParser().send(sender, "keyframe.out-of-range",
                        Map.of("index", String.valueOf(index),
                                "max", String.valueOf(kfs.size() - 1)));
                return;
            }

            Keyframe old = kfs.get(index);
            Keyframe updated;
            try {
                updated = switch (option.toLowerCase()) {
                    case "x" -> {
                        double x = value.equalsIgnoreCase("here")
                                ? ((Player) sender).getLocation().getX()
                                : Double.parseDouble(value);
                        yield new Keyframe(x, old.y(), old.z(), old.yaw(), old.pitch(),
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "y" -> {
                        double y = value.equalsIgnoreCase("here")
                                ? ((Player) sender).getLocation().getY()
                                : Double.parseDouble(value);
                        yield new Keyframe(old.x(), y, old.z(), old.yaw(), old.pitch(),
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "z" -> {
                        double z = value.equalsIgnoreCase("here")
                                ? ((Player) sender).getLocation().getZ()
                                : Double.parseDouble(value);
                        yield new Keyframe(old.x(), old.y(), z, old.yaw(), old.pitch(),
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "yaw" -> {
                        float yaw = value.equalsIgnoreCase("here")
                                ? ((Player) sender).getLocation().getYaw()
                                : Float.parseFloat(value);
                        yield new Keyframe(old.x(), old.y(), old.z(), yaw, old.pitch(),
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "pitch" -> {
                        float pitch = value.equalsIgnoreCase("here")
                                ? ((Player) sender).getLocation().getPitch()
                                : Float.parseFloat(value);
                        yield new Keyframe(old.x(), old.y(), old.z(), old.yaw(), pitch,
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "position" -> {
                        org.bukkit.Location loc = ((Player) sender).getLocation();
                        yield new Keyframe(loc.getX(), loc.getY(), loc.getZ(), old.yaw(), old.pitch(),
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "rotation" -> {
                        org.bukkit.Location loc = ((Player) sender).getLocation();
                        yield new Keyframe(old.x(), old.y(), old.z(), loc.getYaw(), loc.getPitch(),
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "transform" -> {
                        org.bukkit.Location loc = ((Player) sender).getLocation();
                        yield new Keyframe(loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch(),
                                old.tickOffset(), old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "tick" -> {
                        long tick = Long.parseLong(value);
                        if (tick < 0)
                            throw new IllegalArgumentException("tick must be >= 0");
                        if (index == 0 && tick != 0)
                            throw new IllegalArgumentException("the first keyframe must always have tick=0");
                        if (index > 0 && tick < kfs.get(index - 1).tickOffset())
                            throw new IllegalArgumentException(
                                    "tick must be >= previous keyframe tick (" +
                                            kfs.get(index - 1).tickOffset() + ")");
                        if (index < kfs.size() - 1 && kfs.get(index + 1).tickOffset() != 0
                                && tick > kfs.get(index + 1).tickOffset())
                            throw new IllegalArgumentException(
                                    "tick must be <= next keyframe tick (" +
                                            kfs.get(index + 1).tickOffset() + ")");
                        if (tick > existing.getDurationTicks())
                            throw new IllegalArgumentException(
                                    "tick must be <= cinematic duration (" +
                                            existing.getDurationTicks() + ")");
                        yield new Keyframe(old.x(), old.y(), old.z(), old.yaw(), old.pitch(),
                                tick, old.interpolation(), old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    }
                    case "interpolation" -> new Keyframe(old.x(), old.y(), old.z(), old.yaw(), old.pitch(),
                            old.tickOffset(), parseInterpolatorOrInherit(value),
                            old.easing(), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    case "easing" -> new Keyframe(old.x(), old.y(), old.z(), old.yaw(), old.pitch(),
                            old.tickOffset(), old.interpolation(),
                            parseEasingOrInherit(value), old.showPlayers(), old.showCinematicPlayer(), old.actions());
                    case "show-players" -> new Keyframe(old.x(), old.y(), old.z(), old.yaw(), old.pitch(),
                            old.tickOffset(), old.interpolation(),
                            old.easing(), parseBooleanOrInherit(value), old.showCinematicPlayer(), old.actions());
                    case "show-cinematic-player" -> new Keyframe(old.x(), old.y(), old.z(), old.yaw(),
                            old.pitch(), old.tickOffset(), old.interpolation(),
                            old.easing(), old.showPlayers(), parseBooleanOrInherit(value), old.actions());
                    default -> throw new IllegalArgumentException("Unknown option: " + option);
                };
            } catch (IllegalArgumentException e) {
                plugin.getMessageParser().send(sender, "keyframe.set-invalid-value",
                        Map.of("option", option, "value", value, "reason", e.getMessage()));
                return;
            }

            List<Keyframe> newKfs = new ArrayList<>(kfs);
            newKfs.set(index, updated);
            CinematicBuilder freshBuilder = new CinematicBuilder()
                    .interpolator(existing.getInterpolator())
                    .duration(existing.getDurationTicks())
                    .showPlayers(existing.isShowPlayers())
                    .showCinematicPlayer(existing.isShowCinematicPlayer())
                    .showNpcToOthers(existing.isShowNpcToOthers())
                    .closeLoop(existing.isCloseLoop())
                    .loop(existing.isLoop());
            newKfs.forEach(freshBuilder::addKeyframe);
            plugin.getCinematicStorage().save(id, freshBuilder.build());

            String displayValue = switch (option.toLowerCase()) {
                case "position" -> String.format("here (%.3f, %.3f, %.3f)",
                        updated.x(), updated.y(), updated.z());
                case "rotation" -> String.format("here (yaw=%.2f, pitch=%.2f)",
                        updated.yaw(), updated.pitch());
                case "transform" -> String.format("here (%.3f, %.3f, %.3f, yaw=%.2f, pitch=%.2f)",
                        updated.x(), updated.y(), updated.z(), updated.yaw(), updated.pitch());
                default -> value.equalsIgnoreCase("here") && isPlayerOption
                        ? value + " (" + formatPositionValue(option, updated) + ")"
                        : value;
            };
            plugin.getMessageParser().send(sender, "keyframe.set-success",
                    Map.of("index", String.valueOf(index), "option", option, "value", displayValue));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    // ── Info / set ───────────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam info <id>")
    @CommandDescription("Show all config options for a cinematic")
    @Permission("splineshot.use")
    public void onInfo(CommandSender sender,
                       @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(path -> {
            plugin.sendMessage(sender, Component.text()
                    .append(plugin.getMessageParser().getPrefix())
                    .append(Component.text(id, NamedTextColor.YELLOW)
                            .decorate(TextDecoration.BOLD))
                    .build());
            sendInfoLine(sender, "interpolation", path.getInterpolator().getName());
            sendInfoLine(sender, "duration", path.getDurationTicks() + " ticks (" +
                    String.format("%.1f", path.getDurationTicks() / 20.0) + "s)");
            sendInfoLine(sender, "keyframes", String.valueOf(path.getKeyframes().size()));
            sendInfoLine(sender, "show-players", String.valueOf(path.isShowPlayers()));
            sendInfoLine(sender, "show-cinematic-player", String.valueOf(path.isShowCinematicPlayer()));
            sendInfoLine(sender, "show-npc-to-others", String.valueOf(path.isShowNpcToOthers()));
            sendInfoLine(sender, "close-loop", String.valueOf(path.isCloseLoop()));
            sendInfoLine(sender, "loop", String.valueOf(path.isLoop()));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam set <id> <option> <value>")
    @CommandDescription("Set a config option on a cinematic")
    @Permission("splineshot.admin")
    public void onSet(CommandSender sender,
                      @Argument(value = "id", suggestions = "cinematic-ids") String id,
                      @Argument(value = "option", suggestions = "cinematic-options") String option,
                      @Argument(value = "value", suggestions = "cinematic-option-values") String value) {

        if (!OPTIONS.contains(option.toLowerCase())) {
            plugin.getMessageParser().send(sender, "cinematic.set-invalid-option",
                    Map.of("option", option));
            return;
        }

        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            CinematicBuilder builder = copyWith(existing);
            try {
                switch (option.toLowerCase()) {
                    case "interpolation" -> builder.interpolator(Interpolator.fromName(value));
                    case "duration" -> builder.duration(Long.parseLong(value));
                    case "show-players" -> builder.showPlayers(parseBoolean(value));
                    case "show-cinematic-player" -> builder.showCinematicPlayer(parseBoolean(value));
                    case "show-npc-to-others" -> builder.showNpcToOthers(parseBoolean(value));
                    case "close-loop" -> builder.closeLoop(parseBoolean(value));
                    case "loop" -> builder.loop(parseBoolean(value));
                }
            } catch (IllegalArgumentException e) {
                plugin.getMessageParser().send(sender, "cinematic.set-invalid-value",
                        Map.of("option", option, "value", value));
                return;
            }
            plugin.getCinematicStorage().save(id, builder.build());
            plugin.getMessageParser().send(sender, "cinematic.set-success",
                    Map.of("id", id, "option", option, "value", value));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    // ── Visualize ────────────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam visualize <id>")
    @CommandDescription("Visualize a cinematic's keyframes and spline path with particles (10 s)")
    @Permission("splineshot.use")
    public void onVisualize(Player sender,
                            @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(path -> {
            if (path.getKeyframes().isEmpty()) {
                plugin.getMessageParser().send(sender, "visualizer.no-keyframes", Map.of("id", id));
                return;
            }

            UUID uuid = sender.getUniqueId();
            PathVisualizer existing = visualizers.remove(uuid);
            if (existing != null) existing.stop();

            PathVisualizer viz = new PathVisualizer(plugin, sender, path);
            visualizers.put(uuid, viz);
            viz.start();

            plugin.getMessageParser().send(sender, "visualizer.started", Map.of("id", id));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam stopvisualize")
    @CommandDescription("Stop an active path visualization")
    @Permission("splineshot.use")
    public void onStopVisualize(Player sender) {
        PathVisualizer viz = visualizers.remove(sender.getUniqueId());
        if (viz == null || !viz.isRunning()) {
            plugin.getMessageParser().send(sender, "visualizer.not-running");
            return;
        }
        viz.stop();
        plugin.getMessageParser().send(sender, "visualizer.stopped");
    }

    // ── Triggers ─────────────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam triggers")
    @CommandDescription("List all registered triggers")
    @Permission("splineshot.use")
    public void onTriggers(CommandSender sender) {
        var ids = plugin.getTriggerRegistry().ids();
        if (ids.isEmpty()) {
            plugin.getMessageParser().send(sender, "trigger.none");
            return;
        }
        plugin.sendMessage(sender, plugin.getMessageParser().getPrefix());
        for (String id : ids) {
            plugin.getTriggerRegistry().get(id).ifPresent(t -> {
                String type = switch (t) {
                    case RegionEnterTrigger ignored -> "REGION_ENTER";
                    case BlockInteractTrigger ignored -> "BLOCK_INTERACT";
                    case CommandTrigger ignored -> "COMMAND";
                    default -> "CUSTOM";
                };
                AbstractTrigger at = t instanceof AbstractTrigger a ? a : null;
                String detail = "";
                if (at != null) {
                    detail = " [cooldown=" + at.getCooldownSeconds() + "s"
                            + (at.isOnce() ? ", once" : "")
                            + (at.getSpeedMultiplier() != 1.0 ? ", speed=" + at.getSpeedMultiplier() + "x" : "")
                            + (!at.getPermission().isEmpty() ? ", perm=" + at.getPermission() : "")
                            + "]";
                }
                plugin.sendMessage(sender, Component.text()
                        .append(Component.text("  " + id, NamedTextColor.GOLD))
                        .append(Component.text(" " + type + " → " + t.getCinematicId(), NamedTextColor.WHITE))
                        .append(Component.text(detail, NamedTextColor.GRAY))
                        .build());
            });
        }
    }

    @Command("splineshot|ss|cam trigger <triggerId> <player>")
    @CommandDescription("Manually fire a trigger for a player")
    @Permission("splineshot.admin")
    public void onTrigger(CommandSender sender,
                          @Argument(value = "triggerId", suggestions = "trigger-ids") String triggerId,
                          @Argument("player") Player target) {
        plugin.getTriggerRegistry().get(triggerId).ifPresentOrElse(trigger -> {
            if (!trigger.canFire(target)) {
                plugin.getMessageParser().send(sender, "trigger.cannot-fire",
                        Map.of("trigger", triggerId, "player", target.getName()));
                return;
            }
            trigger.fire(target);
            plugin.getMessageParser().send(sender, "trigger.fired",
                    Map.of("trigger", triggerId, "player", target.getName()));
        }, () -> plugin.getMessageParser().send(sender, "trigger.not-found",
                Map.of("trigger", triggerId)));
    }

    // ── Keyframe actions ──────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam addaction command <id> <index> <command>")
    @CommandDescription("Add a console command action to a keyframe. Use {player} for the player name.")
    @Permission("splineshot.admin")
    public void onAddActionCommand(CommandSender sender,
                                   @Argument(value = "id", suggestions = "cinematic-ids") String id,
                                   @Argument("index") int index,
                                   @Argument("command") String command) {
        addActionToKeyframe(sender, id, index, new CommandAction(command));
    }

    @Command("splineshot|ss|cam addaction sound <id> <index> <sound>")
    @CommandDescription("Add a sound action to a keyframe. Sound: e.g. entity.experience_orb.pickup")
    @Permission("splineshot.admin")
    public void onAddActionSound(CommandSender sender,
                                 @Argument(value = "id", suggestions = "cinematic-ids") String id,
                                 @Argument("index") int index,
                                 @Argument("sound") String sound) {
        addActionToKeyframe(sender, id, index, new SoundAction(sound, 1.0f, 1.0f));
    }

    @Command("splineshot|ss|cam addaction title <id> <index> <title>")
    @CommandDescription("Add a title action to a keyframe. Format: title|subtitle (MiniMessage). Timing defaults: 5/60/10 ticks.")
    @Permission("splineshot.admin")
    public void onAddActionTitle(CommandSender sender,
                                 @Argument(value = "id", suggestions = "cinematic-ids") String id,
                                 @Argument("index") int index,
                                 @Argument("title") String titleStr) {
        // Allow "Title|Subtitle" pipe-separated input
        String[] parts = titleStr.split("\\|", 2);
        String title = parts[0];
        String subtitle = parts.length > 1 ? parts[1] : "";
        addActionToKeyframe(sender, id, index,
                new TitleAction(title, subtitle,
                        SubtitleEntry.DEFAULT_FADE_IN,
                        SubtitleEntry.DEFAULT_STAY,
                        SubtitleEntry.DEFAULT_FADE_OUT));
    }

    @Command("splineshot|ss|cam removeaction <id> <index> <actionIndex>")
    @CommandDescription("Remove a keyframe action by its index within the keyframe")
    @Permission("splineshot.admin")
    public void onRemoveAction(CommandSender sender,
                               @Argument(value = "id", suggestions = "cinematic-ids") String id,
                               @Argument("index") int kfIndex,
                               @Argument("actionIndex") int actionIndex) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            List<Keyframe> kfs = existing.getKeyframes();
            if (kfIndex < 0 || kfIndex >= kfs.size()) {
                plugin.getMessageParser().send(sender, "keyframe.out-of-range",
                        Map.of("index", String.valueOf(kfIndex), "max", String.valueOf(kfs.size() - 1)));
                return;
            }
            Keyframe kf = kfs.get(kfIndex);
            if (actionIndex < 0 || actionIndex >= kf.actions().size()) {
                plugin.getMessageParser().send(sender, "action.out-of-range",
                        Map.of("index", String.valueOf(actionIndex),
                                "max", String.valueOf(Math.max(0, kf.actions().size() - 1))));
                return;
            }
            List<KeyframeAction> newActions = new ArrayList<>(kf.actions());
            newActions.remove(actionIndex);
            replaceKeyframe(existing, id, kfIndex,
                    new Keyframe(kf.x(), kf.y(), kf.z(), kf.yaw(), kf.pitch(),
                            kf.tickOffset(), kf.interpolation(), kf.easing(),
                            kf.showPlayers(), kf.showCinematicPlayer(), newActions));
            plugin.getMessageParser().send(sender, "action.removed",
                    Map.of("index", String.valueOf(actionIndex), "kf", String.valueOf(kfIndex)));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    // ── Subtitle track ────────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam subtitles <id>")
    @CommandDescription("List all subtitle entries for a cinematic")
    @Permission("splineshot.use")
    public void onSubtitles(CommandSender sender,
                            @Argument(value = "id", suggestions = "cinematic-ids") String id) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(path -> {
            List<SubtitleEntry> subs = path.getSubtitles();
            if (subs.isEmpty()) {
                plugin.getMessageParser().send(sender, "subtitle.none");
                return;
            }
            plugin.sendMessage(sender, Component.text()
                    .append(plugin.getMessageParser().getPrefix())
                    .append(Component.text(id + " — " + subs.size() + " subtitle(s)", NamedTextColor.YELLOW))
                    .build());
            for (int i = 0; i < subs.size(); i++) {
                SubtitleEntry sub = subs.get(i);
                plugin.sendMessage(sender, Component.text()
                        .append(Component.text("  #" + i + " ", NamedTextColor.GOLD))
                        .append(Component.text("tick=" + sub.tick() + " ", NamedTextColor.AQUA))
                        .append(Component.text("[" + sub.fadeIn() + "/" + sub.stay() + "/" + sub.fadeOut() + "] ", NamedTextColor.GRAY))
                        .append(Component.text(sub.text(), NamedTextColor.WHITE))
                        .build());
            }
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam addsubtitle <id> <tick> <text>")
    @CommandDescription("Add a subtitle entry to the cinematic track. Text supports MiniMessage. Timing defaults: 5/60/10 ticks.")
    @Permission("splineshot.admin")
    public void onAddSubtitle(CommandSender sender,
                              @Argument(value = "id", suggestions = "cinematic-ids") String id,
                              @Argument("tick") long tick,
                              @Argument("text") String text) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            SubtitleEntry entry = new SubtitleEntry(tick, text,
                    SubtitleEntry.DEFAULT_FADE_IN, SubtitleEntry.DEFAULT_STAY, SubtitleEntry.DEFAULT_FADE_OUT);
            plugin.getCinematicStorage().save(id, copyWith(existing).addSubtitle(entry).build());
            plugin.getMessageParser().send(sender, "subtitle.added",
                    Map.of("tick", String.valueOf(tick)));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    @Command("splineshot|ss|cam removesubtitle <id> <index>")
    @CommandDescription("Remove a subtitle entry by index")
    @Permission("splineshot.admin")
    public void onRemoveSubtitle(CommandSender sender,
                                 @Argument(value = "id", suggestions = "cinematic-ids") String id,
                                 @Argument("index") int index) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            List<SubtitleEntry> subs = existing.getSubtitles();
            if (index < 0 || index >= subs.size()) {
                plugin.getMessageParser().send(sender, "subtitle.out-of-range",
                        Map.of("index", String.valueOf(index), "max", String.valueOf(Math.max(0, subs.size() - 1))));
                return;
            }
            List<SubtitleEntry> newSubs = new ArrayList<>(subs);
            newSubs.remove(index);
            plugin.getCinematicStorage().save(id,
                    copyWith(existing).subtitles(newSubs).build());
            plugin.getMessageParser().send(sender, "subtitle.removed",
                    Map.of("index", String.valueOf(index)));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    // ── List / reload ────────────────────────────────────────────────────────────

    @Command("splineshot|ss|cam list")
    @CommandDescription("List all cinematics")
    @Permission("splineshot.use")
    public void onList(CommandSender sender) {
        var ids = plugin.getCinematicStorage().list();
        if (ids.isEmpty()) {
            plugin.getMessageParser().send(sender, "cinematic.none");
            return;
        }
        plugin.sendMessage(sender, plugin.getMessageParser().getPrefix());
        ids.forEach(id -> sender.sendMessage("  - " + id));
    }

    @Command("splineshot|ss|cam reload")
    @CommandDescription("Reload SplineShot configuration")
    @Permission("splineshot.admin")
    public void onReload(CommandSender sender) {
        plugin.getConfigManager().reload();
        plugin.getMessageParser().reload();
        plugin.getCinematicStorage().reload();
        plugin.getTriggerLoader().load();
        plugin.getMessageParser().send(sender, "general.reload");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────────

    private static String formatPositionValue(String option, Keyframe kf) {
        return switch (option.toLowerCase()) {
            case "x" -> String.format("%.3f", kf.x());
            case "y" -> String.format("%.3f", kf.y());
            case "z" -> String.format("%.3f", kf.z());
            case "yaw" -> String.format("%.2f", kf.yaw());
            case "pitch" -> String.format("%.2f", kf.pitch());
            default -> "?";
        };
    }

    private void addActionToKeyframe(CommandSender sender, String id, int kfIndex, KeyframeAction action) {
        plugin.getCinematicStorage().load(id).ifPresentOrElse(existing -> {
            List<Keyframe> kfs = existing.getKeyframes();
            if (kfIndex < 0 || kfIndex >= kfs.size()) {
                plugin.getMessageParser().send(sender, "keyframe.out-of-range",
                        Map.of("index", String.valueOf(kfIndex), "max", String.valueOf(kfs.size() - 1)));
                return;
            }
            Keyframe kf = kfs.get(kfIndex);
            List<KeyframeAction> newActions = new ArrayList<>(kf.actions());
            newActions.add(action);
            replaceKeyframe(existing, id, kfIndex,
                    new Keyframe(kf.x(), kf.y(), kf.z(), kf.yaw(), kf.pitch(),
                            kf.tickOffset(), kf.interpolation(), kf.easing(),
                            kf.showPlayers(), kf.showCinematicPlayer(), newActions));
            plugin.getMessageParser().send(sender, "action.added",
                    Map.of("type", action.typeName(), "kf", String.valueOf(kfIndex)));
        }, () -> plugin.getMessageParser().send(sender, "cinematic.not-found", Map.of("id", id)));
    }

    private void replaceKeyframe(CameraPath existing, String id, int kfIndex, Keyframe updated) {
        List<Keyframe> newKfs = new ArrayList<>(existing.getKeyframes());
        newKfs.set(kfIndex, updated);
        CinematicBuilder b = copyWith(existing);
        // copyWith already added existing keyframes — rebuild with new list instead
        CinematicBuilder fresh = new CinematicBuilder()
                .interpolator(existing.getInterpolator())
                .duration(existing.getDurationTicks())
                .showPlayers(existing.isShowPlayers())
                .showCinematicPlayer(existing.isShowCinematicPlayer())
                .showNpcToOthers(existing.isShowNpcToOthers())
                .closeLoop(existing.isCloseLoop())
                .loop(existing.isLoop())
                .subtitles(existing.getSubtitles());
        newKfs.forEach(fresh::addKeyframe);
        plugin.getCinematicStorage().save(id, fresh.build());
    }

    /**
     * Returns a CinematicBuilder pre-populated with every field from {@code path},
     * including all existing keyframes. Use this as the base for any mutation so
     * no option is accidentally dropped.
     */
    private CinematicBuilder copyWith(CameraPath path) {
        CinematicBuilder b = new CinematicBuilder()
                .interpolator(path.getInterpolator())
                .duration(path.getDurationTicks())
                .showPlayers(path.isShowPlayers())
                .showCinematicPlayer(path.isShowCinematicPlayer())
                .showNpcToOthers(path.isShowNpcToOthers())
                .closeLoop(path.isCloseLoop())
                .loop(path.isLoop())
                .subtitles(path.getSubtitles());
        path.getKeyframes().forEach(b::addKeyframe);
        return b;
    }

    private void sendInfoLine(CommandSender sender, String key, String value) {
        plugin.sendMessage(sender, Component.text()
                .append(Component.text("  " + key + ": ", NamedTextColor.GRAY))
                .append(Component.text(value, NamedTextColor.WHITE))
                .build());
    }

    private static boolean parseBoolean(String value) {
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        throw new IllegalArgumentException("Expected true or false, got: " + value);
    }

    private static Boolean parseBooleanOrInherit(String value) {
        if (value.equalsIgnoreCase("inherit")) return null;
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        throw new IllegalArgumentException("Expected true, false, or inherit, got: " + value);
    }

    private static Interpolator parseInterpolatorOrInherit(String value) {
        if (value.equalsIgnoreCase("inherit")) return null;
        return Interpolator.fromName(value);
    }

    private static EasingFunction parseEasingOrInherit(String value) {
        if (value.equalsIgnoreCase("inherit")) return null;
        return EasingFunction.fromName(value);
    }
}
