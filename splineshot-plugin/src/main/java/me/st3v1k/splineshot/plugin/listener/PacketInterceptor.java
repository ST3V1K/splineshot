package me.st3v1k.splineshot.plugin.listener;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Intercepts outbound packets to enforce two cinematic illusions:
 *
 * <ol>
 *   <li><b>Gamemode suppression</b> — when the server sends a
 *       {@code PlayerInfoUpdate(UPDATE_GAME_MODE)} that would reveal a cinematic
 *       player's SPECTATOR gamemode to other clients, the entry is either removed
 *       (if it's the only action) or patched to show their previous gamemode.</li>
 * </ol>
 *
 * <p>Registered once during plugin enable via
 * {@code PacketEvents.getAPI().getEventManager().registerListener(...)}.
 */
public class PacketInterceptor extends PacketListenerAbstract {

    private final SplineShotPlugin plugin;

    public PacketInterceptor(SplineShotPlugin plugin) {
        super(PacketListenerPriority.HIGH);
        this.plugin = plugin;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.PLAYER_INFO_UPDATE) return;

        // Identify the player receiving this packet
        Player recipient = event.getPlayer();
        if (recipient == null) return;

        WrapperPlayServerPlayerInfoUpdate wrapper = new WrapperPlayServerPlayerInfoUpdate(event);
        EnumSet<WrapperPlayServerPlayerInfoUpdate.Action> actions = wrapper.getActions();

        // We only care about packets that update gamemode
        if (!actions.contains(WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_GAME_MODE)) return;

        List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> entries = wrapper.getEntries();
        List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> patched = new ArrayList<>(entries.size());
        boolean changed = false;

        for (WrapperPlayServerPlayerInfoUpdate.PlayerInfo info : entries) {
            // Is this entry for a player currently in a cinematic?
            if (info.getGameMode() == GameMode.SPECTATOR
                    && plugin.getCinematicManager().getActive(info.getGameProfile().getUUID()).isPresent()) {

                // If this packet ONLY updates gamemode, cancel the whole entry by skipping it.
                // If it also carries other actions (ADD_PLAYER, etc.) we patch the gamemode field
                // to SURVIVAL so the tab list still gets the entry but shows a normal gamemode.
                if (actions.size() == 1) {
                    // Pure gamemode update — drop the entry entirely
                    changed = true;
                    continue;
                } else {
                    // Mixed action — patch gamemode to SURVIVAL
                    patched.add(new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(
                            info.getGameProfile(),
                            info.isListed(),
                            info.getLatency(),
                            GameMode.SURVIVAL,
                            info.getDisplayName(),
                            info.getChatSession()
                    ));
                    changed = true;
                    continue;
                }
            }
            patched.add(info);
        }

        if (!changed) return;

        if (patched.isEmpty()) {
            // All entries were suppressed — cancel the whole packet
            event.setCancelled(true);
            return;
        }

        // Re-write the packet with the patched entries
        WrapperPlayServerPlayerInfoUpdate replacement =
                new WrapperPlayServerPlayerInfoUpdate(actions, patched);
        event.setLastUsedWrapper(replacement);
    }
}
