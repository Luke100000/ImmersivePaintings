package net.conczin.immersive_paintings.neoforge.platform;

import net.conczin.immersive_paintings.ImmersivePaintings;
import net.conczin.immersive_paintings.Permission;
import net.conczin.immersive_paintings.platform.IPlatformHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class NeoForgePlatformHelper implements IPlatformHelper {
    private static final Map<Permission, PermissionNode<Boolean>> NODES = new EnumMap<>(Permission.class);

    static {
        for (Permission permission : Permission.values()) {
            NODES.put(permission, new PermissionNode<>(ImmersivePaintings.MOD_ID, permission.getName(), PermissionTypes.BOOLEAN,
                    (player, uuid, context) -> player != null && permission.hasFallbackLevel(player.permissions())));
        }
    }

    public static List<PermissionNode<?>> getNodes() {
        return List.copyOf(NODES.values());
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean hasPermission(ServerPlayer player, Permission permission) {
        return PermissionAPI.getPermission(player, NODES.get(permission));
    }
}
