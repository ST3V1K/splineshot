package me.st3v1k.splineshot.plugin.npc;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import lombok.RequiredArgsConstructor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A fake player entity (NPC) sent via PacketEvents to represent the cinematic player's body
 * while they are in spectator mode.
 *
 * <p>When {@code showToOthers} is false the NPC is only sent to the cinematic player themselves
 * (so they can see their own body in the scene). When true it is also sent to every other
 * online player so the cinematic player appears to be standing normally to spectators.
 */
@RequiredArgsConstructor
public class CinematicNpc {

    /** The player whose skin/profile this NPC copies. */
    private final Player cinematicPlayer;
    private final int entityId;
    private final UUID npcUuid;

    /**
     * Sends spawn packets to the given recipient. Call once per target player.
     */
    private void spawnFor(Player recipient, Location location) {
        User user = PacketEvents.getAPI().getPlayerManager().getUser(recipient);
        if (user == null) return;

        UserProfile profile = buildProfile();

        List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> infoList = new ArrayList<>();
        infoList.add(new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(
                profile, false, 0, GameMode.SURVIVAL, null, null));
        user.sendPacket(new WrapperPlayServerPlayerInfoUpdate(
                WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER, infoList));

        user.sendPacket(new WrapperPlayServerSpawnEntity(
                entityId, npcUuid, EntityTypes.PLAYER,
                SpigotConversionUtil.fromBukkitLocation(location),
                location.getYaw(), 0, null));

        // Enable all skin layers — index 16 = displayed skin parts (byte bitmask)
        // 0x7f = all 7 bits: cape, jacket, left sleeve, right sleeve, left pants, right pants, hat
        user.sendPacket(new WrapperPlayServerEntityMetadata(
                entityId, List.of(new EntityData<>(16, EntityDataTypes.BYTE, (byte) 0x7f))));
    }

    /**
     * Sends destroy packets to the given recipient.
     */
    private void removeFor(Player recipient) {
        User user = PacketEvents.getAPI().getPlayerManager().getUser(recipient);
        if (user == null) return;
        user.sendPacket(new WrapperPlayServerDestroyEntities(entityId));
        user.sendPacket(new WrapperPlayServerPlayerInfoRemove(List.of(npcUuid)));
    }

    /**
     * Spawns the NPC. If {@code showToOthers} is true the NPC is sent to every online player
     * except the cinematic player (who doesn't need to see a duplicate of themselves in the
     * normal entity list) plus sent to the cinematic player themselves so they see their body.
     * If {@code showToOthers} is false only the cinematic player receives the packets.
     */
    public void spawn(Location location, boolean showToOthers) {
        // Always show to the cinematic player themselves
        spawnFor(cinematicPlayer, location);

        if (showToOthers) {
            for (Player online : cinematicPlayer.getServer().getOnlinePlayers()) {
                if (!online.equals(cinematicPlayer)) {
                    spawnFor(online, location);
                }
            }
        }
    }

    /**
     * Removes the NPC from all players who can currently see it.
     * Mirrors the {@code showToOthers} flag used at spawn time.
     */
    public void remove(boolean showToOthers) {
        removeFor(cinematicPlayer);

        if (showToOthers) {
            for (Player online : cinematicPlayer.getServer().getOnlinePlayers()) {
                if (!online.equals(cinematicPlayer)) {
                    removeFor(online);
                }
            }
        }
    }

    /**
     * Sends the NPC to a player who joined after the cinematic started.
     * Only relevant when {@code showNpcToOthers} is true.
     */
    public void spawnForLateJoin(Player joiningPlayer, Location location) {
        if (!joiningPlayer.equals(cinematicPlayer)) {
            spawnFor(joiningPlayer, location);
        }
    }

    /**
     * Removes the NPC from a specific player (e.g. they quit mid-cinematic).
     */
    public void removeFor(Player recipient, boolean showToOthers) {
        if (showToOthers || recipient.equals(cinematicPlayer)) {
            removeFor(recipient);
        }
    }

    private UserProfile buildProfile() {
        User user = PacketEvents.getAPI().getPlayerManager().getUser(cinematicPlayer);
        UserProfile authenticatedProfile = user.getProfile();
        UserProfile profile = new UserProfile(npcUuid, cinematicPlayer.getName());
        profile.getTextureProperties().addAll(authenticatedProfile.getTextureProperties());
        return profile;
    }

    public static int generateEntityId() {
        return (int) (Integer.MAX_VALUE - (Math.random() * 1_000_000));
    }
}
