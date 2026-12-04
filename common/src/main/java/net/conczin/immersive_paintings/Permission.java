package net.conczin.immersive_paintings;

import net.conczin.immersive_paintings.platform.Services;
import net.conczin.immersive_paintings.registration.Configs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.function.IntSupplier;


public enum Permission {
    UPLOAD("upload", () -> Configs.COMMON.uploadPermissionLevel),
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
        return Main.MOD_ID + "." + name;
    }

    public int getFallbackLevel() {
        return fallbackLevel.getAsInt();
    }

    public boolean check(Player player) {
        return player instanceof ServerPlayer serverPlayer && Services.PLATFORM.hasPermission(serverPlayer, this);
    }
}
