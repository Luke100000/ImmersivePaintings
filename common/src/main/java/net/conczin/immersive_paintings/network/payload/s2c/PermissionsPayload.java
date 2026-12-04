package net.conczin.immersive_paintings.network.payload.s2c;

import net.conczin.immersive_paintings.ClientPaintingManager;
import net.conczin.immersive_paintings.ImmersivePaintings;
import net.conczin.immersive_paintings.Permission;
import net.conczin.immersive_paintings.client.gui.ImmersivePaintingScreen;
import net.conczin.immersive_paintings.network.payload.ImmersivePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The GUI is opened client side, but permissions are resolved on the server (e.g., by LuckPerms).
 * Sent on login and on every interaction so the client stays in sync.
 */
public record PermissionsPayload(boolean canUpload, boolean canModerate) implements ImmersivePayload {
    public static final Type<PermissionsPayload> TYPE = new Type<>(ImmersivePaintings.locate("permissions"));
    public static final StreamCodec<FriendlyByteBuf, PermissionsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PermissionsPayload::canUpload,
            ByteBufCodecs.BOOL, PermissionsPayload::canModerate,
            PermissionsPayload::new
    );

    public static PermissionsPayload of(ServerPlayer player) {
        return new PermissionsPayload(Permission.UPLOAD.check(player), Permission.MODERATE.check(player));
    }

    @Override
    public void handle(Player player, Runner runner) {
        boolean canUpload = canUpload();
        boolean canModerate = canModerate();

        runner.run(() -> {
            if (ClientPaintingManager.setPermissions(canUpload, canModerate) && Minecraft.getInstance().gui.screen() instanceof ImmersivePaintingScreen screen) {
                screen.refreshPage();
            }
        });
    }

    @Override
    public Type<PermissionsPayload> type() {
        return TYPE;
    }
}
