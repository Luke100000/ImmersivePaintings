package net.conczin.immersive_paintings.network.payload.s2c;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.conczin.immersive_paintings.Main;
import net.conczin.immersive_paintings.client.gui.ImmersivePaintingScreen;
import net.conczin.immersive_paintings.network.payload.ImmersivePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;

public record OpenGuiPayload(GuiType guiType, int entityId, int minResolution, int maxResolution, boolean showOtherPlayersPaintings, boolean canUpload, boolean canModerate) implements ImmersivePayload {
    public static final Type<OpenGuiPayload> TYPE = new Type<>(Main.locate("open_gui"));
    public static final StreamCodec<FriendlyByteBuf, OpenGuiPayload> STREAM_CODEC = StreamCodec.ofMember(OpenGuiPayload::write, OpenGuiPayload::new);

    private OpenGuiPayload(FriendlyByteBuf buf) {
        this(GuiType.STREAM_CODEC.decode(buf), buf.readInt(), buf.readInt(), buf.readInt(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        GuiType.STREAM_CODEC.encode(buf, guiType);
        buf.writeInt(entityId);
        buf.writeInt(minResolution);
        buf.writeInt(maxResolution);
        buf.writeBoolean(showOtherPlayersPaintings);
        buf.writeBoolean(canUpload);
        buf.writeBoolean(canModerate);
    }

    @Override
    public void handle(Player player, Runner runnable) {
        GuiType type = guiType();
        int entityId = entityId();
        int minResolution = minResolution();
        int maxResolution = maxResolution();
        boolean showOtherPlayersPaintings = showOtherPlayersPaintings();
        boolean canUpload = canUpload();
        boolean canModerate = canModerate();

        runnable.run(() -> {
            if (type == GuiType.EDITOR)
                ScreenProxy.load(entityId, minResolution, maxResolution, showOtherPlayersPaintings, canUpload, canModerate);
        });
    }

    @Override
    public Type<OpenGuiPayload> type() {
        return TYPE;
    }

    public enum GuiType implements StringRepresentable {
        EDITOR;

        public static final Codec<GuiType> CODEC = StringRepresentable.fromEnum(GuiType::values);
        public static final StreamCodec<ByteBuf, GuiType> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

        public String getSerializedName() {
            return name();
        }
    }

    // Move to different class so that the network registration does not think Screen is being loaded on the server
    private static class ScreenProxy {
        public static void load(int entityId, int minResolution, int maxResolution, boolean showOtherPlayersPaintings, boolean canUpload, boolean canModerate) {
            ImmersivePaintingScreen screen = new ImmersivePaintingScreen(
                    entityId,
                    minResolution, maxResolution,
                    showOtherPlayersPaintings, canUpload, canModerate
            );

            // The painting might have been removed in the meantime
            if (screen.entity != null) {
                Minecraft.getInstance().setScreen(screen);
            }
        }
    }
}
