package net.conczin.immersive_paintings.compat;

import net.conczin.immersive_paintings.Painting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.awt.image.BufferedImage;
import java.util.List;

public class JoyOfPaintingCompat implements PaintingImporter {
    @Override
    public Result read(ItemStack stack, ServerPlayer player) {
        ResourceLocation location = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!location.getNamespace().equals("xercapaint")) return null;

        // size in blocks
        String path = location.getPath();
        String size = switch (path.replace("_glass", "")) {
            case "item_canvas" -> "1x1";
            case "item_canvas_large" -> "2x2";
            case "item_canvas_long" -> "2x1";
            case "item_canvas_tall" -> "1x2";
            default -> path.substring(path.lastIndexOf('_') + 1); // e.g. item_canvas_3x2
        };
        if (!size.matches("\\dx\\d")) return null;

        int width = (size.charAt(0) - '0') * 16;
        int height = (size.charAt(2) - '0') * 16;
        if (!(getComponent(stack, "canvas_pixels") instanceof List<?> pixels) || pixels.size() != width * height) {
            return null;
        }

        boolean glass = path.startsWith("item_canvas_glass");
        BufferedImage image = new BufferedImage(width, height, glass ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < pixels.size(); i++) {
            if (!(pixels.get(i) instanceof Integer color)) return null;
            image.setRGB(i % width, i / width, color);
        }

        Object title = getComponent(stack, "canvas_title");
        Object author = getComponent(stack, "canvas_author");
        return new Result(image, 16,
                title instanceof String text ? text : "Unnamed Painting #" + Math.floorMod(pixels.hashCode(), 1048576),
                author instanceof String text ? text : "Unknown Author", Painting.Type.XERCA
        );
    }

    private static Object getComponent(ItemStack stack, String name) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("xercapaint", name));
        return type == null ? null : stack.get(type);
    }
}
