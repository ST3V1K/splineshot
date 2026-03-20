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

@RequiredArgsConstructor
public class CinematicNpc {

    private final Player viewer;
    private final int entityId;
    private final UUID npcUuid;

    public void spawn(Location location) {
        User user = PacketEvents.getAPI().getPlayerManager().getUser(viewer);

        // PlayerInfo - registers the profile so the client can render the player entity
        UserProfile profile = buildProfile();
        List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> playerInfoList = new ArrayList<>();
        playerInfoList.add(new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(
                profile,
                false,
                0,
                GameMode.SURVIVAL,
                null,
                null
        ));
        WrapperPlayServerPlayerInfoUpdate infoPacket = new WrapperPlayServerPlayerInfoUpdate(
                WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER,
                playerInfoList
        );
        user.sendPacket(infoPacket);

        // Spawn the player entity
        WrapperPlayServerSpawnEntity spawnPacket = new WrapperPlayServerSpawnEntity(
                entityId,
                npcUuid,
                EntityTypes.PLAYER,
                SpigotConversionUtil.fromBukkitLocation(location),
                location.getYaw(),
                0,
                null
        );
        user.sendPacket(spawnPacket);

        // Enable all skin layers - index 16 = displayed skin parts (byte bitmask)
        // 0x7f = all 7 bits set: cape, jacket, left sleeve, right sleeve, left pants, right pants, hat
        user.sendPacket(new WrapperPlayServerEntityMetadata(
                entityId,
                List.of(new EntityData<>(16, EntityDataTypes.BYTE, (byte) 0x7f))
        ));
    }

    public void remove() {
        User user = PacketEvents.getAPI().getPlayerManager().getUser(viewer);
        user.sendPacket(new WrapperPlayServerDestroyEntities(entityId));
        user.sendPacket(new WrapperPlayServerPlayerInfoRemove(List.of(npcUuid)));
    }

    private UserProfile buildProfile() {
        User user = PacketEvents.getAPI().getPlayerManager().getUser(viewer);
        UserProfile authenticatedProfile = user.getProfile();
        UserProfile profile = new UserProfile(npcUuid, viewer.getName());
        profile.getTextureProperties().addAll(authenticatedProfile.getTextureProperties());
        return profile;
    }

    public static int generateEntityId() {
        return (int) (Integer.MAX_VALUE - (Math.random() * 1_000_000));
    }
}