package me.st3v1k.splineshot.plugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Map;

public final class MessageParser {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final SplineShotPlugin plugin;
    private FileConfiguration messages;
    private String prefix;

    public MessageParser(SplineShotPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
        prefix = messages.getString("prefix", "");
    }

    /**
     * Parse a message from messages.yml by key, with no placeholders.
     * Example key: "cinematic.started"
     */
    public Component parse(String key) {
        return parse(key, Map.of());
    }

    /**
     * Parse a message from messages.yml by key, replacing placeholders.
     * Placeholders are passed as a map of key → value, e.g. Map.of("id", "myCinematic").
     * In messages.yml, reference them as {id} → becomes <id> for MiniMessage.
     */
    public Component parse(String key, Map<String, String> placeholders) {
        String raw = messages.getString(key);
        if (raw == null) {
            plugin.getLogger().warning("Missing message key: " + key);
            return Component.text("Missing message: " + key);
        }
        return MINI_MESSAGE.deserialize(prefix + raw, buildResolvers(placeholders));
    }

    /**
     * Parse a message without prepending the prefix.
     */
    public Component parseRaw(String key, Map<String, String> placeholders) {
        String raw = messages.getString(key);
        if (raw == null) {
            plugin.getLogger().warning("Missing message key: " + key);
            return Component.text("Missing message: " + key);
        }
        return MINI_MESSAGE.deserialize(raw, buildResolvers(placeholders));
    }

    /**
     * Parse a message string directly (not from config), with placeholders.
     * Useful for parsing arbitrary MiniMessage strings.
     */
    public Component parseString(String miniMessage, Map<String, String> placeholders) {
        return MINI_MESSAGE.deserialize(miniMessage, buildResolvers(placeholders));
    }

    private TagResolver buildResolvers(Map<String, String> placeholders) {
        if (placeholders.isEmpty()) return TagResolver.empty();
        //noinspection PatternValidation
        TagResolver[] resolvers = placeholders.entrySet().stream()
                .map(e -> Placeholder.parsed(e.getKey(), e.getValue()))
                .toArray(TagResolver[]::new);
        return TagResolver.resolver(resolvers);
    }

    public Component getPrefix() {
        return MINI_MESSAGE.deserialize(prefix);
    }
}