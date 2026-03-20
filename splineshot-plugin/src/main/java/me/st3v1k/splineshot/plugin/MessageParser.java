package me.st3v1k.splineshot.plugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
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
        if (!file.exists()) plugin.saveResource("messages.yml", false);
        messages = YamlConfiguration.loadConfiguration(file);
        prefix = messages.getString("prefix", "");
    }

    // ── Parse (returns Component for callers that build further) ────────────────

    /** Parse a message by key with no placeholders. */
    public Component parse(String key) {
        return parse(key, Map.of());
    }

    /** Parse a message by key, replacing placeholders. */
    public Component parse(String key, Map<String, String> placeholders) {
        String raw = messages.getString(key);
        if (raw == null) {
            plugin.getLogger().warning("Missing message key: " + key);
            return Component.text("Missing message: " + key);
        }
        return MINI_MESSAGE.deserialize(prefix + raw, buildResolvers(placeholders));
    }

    /** Parse without prepending the prefix. */
    public Component parseRaw(String key, Map<String, String> placeholders) {
        String raw = messages.getString(key);
        if (raw == null) {
            plugin.getLogger().warning("Missing message key: " + key);
            return Component.text("Missing message: " + key);
        }
        return MINI_MESSAGE.deserialize(raw, buildResolvers(placeholders));
    }

    /** Parse an arbitrary MiniMessage string with placeholders. */
    public Component parseString(String miniMessage, Map<String, String> placeholders) {
        return MINI_MESSAGE.deserialize(miniMessage, buildResolvers(placeholders));
    }

    public Component getPrefix() {
        return MINI_MESSAGE.deserialize(prefix);
    }

    // ── Send (parse + deliver via BukkitAudiences in one call) ──────────────────

    /** Parse a message by key and send it to the given sender. */
    public void send(CommandSender sender, String key) {
        plugin.sendMessage(sender, parse(key));
    }

    /** Parse a message by key with placeholders and send it to the given sender. */
    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        plugin.sendMessage(sender, parse(key, placeholders));
    }

    // ── Internal ────────────────────────────────────────────────────────────────

    private TagResolver buildResolvers(Map<String, String> placeholders) {
        if (placeholders.isEmpty()) return TagResolver.empty();
        //noinspection PatternValidation
        TagResolver[] resolvers = placeholders.entrySet().stream()
                .map(e -> Placeholder.parsed(e.getKey(), e.getValue()))
                .toArray(TagResolver[]::new);
        return TagResolver.resolver(resolvers);
    }
}
