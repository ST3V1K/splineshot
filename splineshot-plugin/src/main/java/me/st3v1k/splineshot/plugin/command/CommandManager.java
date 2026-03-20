package me.st3v1k.splineshot.plugin.command;

import lombok.Getter;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.command.CommandSender;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.bukkit.CloudBukkitCapabilities;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.LegacyPaperCommandManager;

public final class CommandManager {

    @Getter
    private final LegacyPaperCommandManager<CommandSender> manager;
    private final AnnotationParser<CommandSender> annotationParser;

    public CommandManager(SplineShotPlugin plugin) {
        manager = LegacyPaperCommandManager.createNative(
                plugin,
                ExecutionCoordinator.simpleCoordinator()
        );

        // Enable Brigadier for better tab completion on Paper/Purpur/Folia
        // Falls back gracefully on Spigot
        if (manager.hasCapability(CloudBukkitCapabilities.NATIVE_BRIGADIER)) {
            manager.registerBrigadier();
        } else if (manager.hasCapability(CloudBukkitCapabilities.ASYNCHRONOUS_COMPLETION)) {
            manager.registerAsynchronousCompletions();
        }

        annotationParser = new AnnotationParser<>(manager, CommandSender.class);

        registerCommands();
    }

    private void registerCommands() {
        annotationParser.parse(new SplineShotCommand());
    }
}