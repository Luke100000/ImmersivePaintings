package net.conczin.immersive_paintings.platform;

import net.conczin.immersive_paintings.Permission;
import net.minecraft.server.level.ServerPlayer;

public interface IPlatformHelper {
    boolean isModLoaded(String modId);

    boolean hasPermission(ServerPlayer player, Permission permission);
}
