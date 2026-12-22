package immersive_paintings.compat;

import immersive_paintings.entity.ImmersivePaintingEntity;
import immersive_paintings.network.c2s.PaintingModifyRequest;
import immersive_paintings.network.c2s.RegisterPaintingRequest;
import immersive_paintings.resources.ByteImage;
import immersive_paintings.resources.Painting;
import immersive_paintings.util.Utils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public class XercaPaintCompat {
    public static boolean interactWithPainting(ImmersivePaintingEntity painting, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        Identifier id = Registries.ITEM.getId(stack.getItem());
        NbtCompound nbt = stack.getNbt();
        if (!id.getNamespace().equals("xercapaint") || nbt == null) {
            return false;
        }

        // size in blocks
        String size = switch (id.getPath().replace("_glass", "")) {
            case "item_canvas" -> "1x1";
            case "item_canvas_large" -> "2x2";
            case "item_canvas_long" -> "2x1";
            case "item_canvas_tall" -> "1x2";
            default -> Utils.lastSplit(id.getPath(), "_"); // e.g. item_canvas_3x2
        };
        if (!size.matches("\\dx\\d")) {
            return false;
        }

        // convert
        ByteImage image = new ByteImage((size.charAt(0) - '0') * 16, (size.charAt(2) - '0') * 16);
        int[] pixels = nbt.getIntArray("pixels");
        if (pixels.length != image.getWidth() * image.getHeight()) {
            return false;
        }
        for (int i = 0; i < pixels.length; i++) {
            image.setPixel(i % image.getWidth(), i / image.getWidth(), pixels[i] >> 16, pixels[i] >> 8, pixels[i], pixels[i] >> 24);
        }

        // title
        String title = nbt.contains("title") ? nbt.getString("title") : nbt.contains("ip_title") ? nbt.getString("ip_title") : ("Unnamed Painting #" + player.getRandom().nextInt(1048576));
        nbt.putString("ip_title", title);

        // apply
        Painting canvas = new Painting(null, image.getWidth() / 16, image.getHeight() / 16, 16, false, painting.isGraffiti());
        Identifier motive = new RegisterPaintingRequest(title, canvas).register(player, image);
        if (motive != null) {
            painting.setMotive(motive);
            new PaintingModifyRequest(painting).receive(player);
        }

        return true;
    }
}
