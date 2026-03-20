package me.st3v1k.splineshot.plugin.command;

import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.CommandDescription;
import org.incendo.cloud.annotations.Permission;

import java.util.Map;

public final class SplineShotCommand {

    @Command("splineshot|ss|cam")
    @CommandDescription("SplineShot main command")
    @Permission("splineshot.use")
    public void onRoot(CommandSender sender) {
        onHelp(sender);
    }

    @Command("splineshot help")
    @CommandDescription("SplineShot main command")
    @Permission("splineshot.help")
    public void onHelp(CommandSender sender) {
        sender.sendMessage(SplineShotPlugin.getMessageParser().getPrefix());
        sender.sendMessage("  /splineshot play <id>");
        sender.sendMessage("  /splineshot stop");
        sender.sendMessage("  /splineshot create <id>");
        sender.sendMessage("  /splineshot delete <id>");
        sender.sendMessage("  /splineshot addkeyframe <id>");
        sender.sendMessage("  /splineshot reload");
    }

    @Command("splineshot play <id>")
    @CommandDescription("Play a cinematic for yourself")
    @Permission("splineshot.use")
    public void onPlay(Player sender, @Argument("id") String id) {
        if (SplineShotPlugin.getCinematicManager().isPlaying(sender)) {
            sender.sendMessage(SplineShotPlugin.getMessageParser().parse("cinematic.already-playing"));
            return;
        }
        SplineShotPlugin.getCinematicManager().play(sender, id);
        sender.sendMessage(SplineShotPlugin.getMessageParser().parse("cinematic.started", Map.of("id", id)));
    }

    @Command("splineshot stop")
    @CommandDescription("Stop the currently playing cinematic")
    @Permission("splineshot.use")
    public void onStop(Player sender) {
        if (!SplineShotPlugin.getCinematicManager().isPlaying(sender)) {
            sender.sendMessage(SplineShotPlugin.getMessageParser().parse("cinematic.not-playing"));
            return;
        }
        SplineShotPlugin.getCinematicManager().stop(sender);
        sender.sendMessage(SplineShotPlugin.getMessageParser().parse("cinematic.stopped"));
    }

    @Command("splineshot create <id>")
    @CommandDescription("Create a new empty cinematic")
    @Permission("splineshot.admin")
    public void onCreate(CommandSender sender, @Argument("id") String id) {
        // TODO: implement creation logic
        sender.sendMessage(SplineShotPlugin.getMessageParser().parse("cinematic.created", Map.of("id", id)));
    }

    @Command("splineshot delete <id>")
    @CommandDescription("Delete an existing cinematic")
    @Permission("splineshot.admin")
    public void onDelete(CommandSender sender, @Argument("id") String id) {
        // TODO: implement deletion logic
        sender.sendMessage(SplineShotPlugin.getMessageParser().parse("cinematic.deleted", Map.of("id", id)));
    }

    @Command("splineshot addkeyframe <id>")
    @CommandDescription("Add a keyframe at your current position to a cinematic")
    @Permission("splineshot.admin")
    public void onAddKeyframe(Player sender, @Argument("id") String id) {
        // TODO: implement keyframe addition logic
        sender.sendMessage(SplineShotPlugin.getMessageParser().parse("keyframe.added"));
    }

    @Command("splineshot reload")
    @CommandDescription("Reload SplineShot configuration")
    @Permission("splineshot.admin")
    public void onReload(CommandSender sender) {
        SplineShotPlugin.getMessageParser().reload();
        // TODO: reload config
        sender.sendMessage(SplineShotPlugin.getMessageParser().parseRaw("prefix", Map.of()));
        sender.sendMessage("Configuration reloaded.");
    }
}