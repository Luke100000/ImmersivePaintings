package net.conczin.immersive_paintings;

import net.conczin.immersive_paintings.platform.Services;
import net.conczin.immersive_paintings.registry.Config;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.player.Player;

import java.util.function.IntSupplier;


public enum Permission {
    UPLOAD("upload", () -> Config.COMMON.uploadPermissionLevel),
    MODERATE("moderate", () -> 4),
    COMMAND("command", () -> 2);

    private final String name;
    private final IntSupplier fallbackLevel;

    Permission(String name, IntSupplier fallbackLevel) {
        this.name = name;
        this.fallbackLevel = fallbackLevel;
    }

    public String getName() {
        return name;
    }

    public String getNode() {
        return ImmersivePaintings.MOD_ID + "." + name;
    }

    public int getFallbackLevel() {
        return fallbackLevel.getAsInt();
    }

    /**
     * Vanilla operator level check, used if no permission mod handles this node.
     */
    public boolean hasFallbackLevel(PermissionSet permissions) {
        return permissions.hasPermission(new net.minecraft.server.permissions.Permission.HasCommandLevel(PermissionLevel.byId(getFallbackLevel())));
    }

    public boolean check(Player player) {
        return player instanceof ServerPlayer serverPlayer && Services.PLATFORM.hasPermission(serverPlayer, this);
    }
}
