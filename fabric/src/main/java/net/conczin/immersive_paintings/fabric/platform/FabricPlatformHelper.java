package net.conczin.immersive_paintings.fabric.platform;

import me.lucko.fabric.api.permissions.v0.Permissions;
import net.conczin.immersive_paintings.Permission;
import net.conczin.immersive_paintings.platform.IPlatformHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

public class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean hasPermission(ServerPlayer player, Permission permission) {
        return Permissions.check(player, permission.getNode(), permission.getFallbackLevel());
    }
}
