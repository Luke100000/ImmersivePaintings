package net.conczin.immersive_paintings;

import net.conczin.immersive_paintings.client.gui.ImmersivePaintingScreen;
import net.conczin.immersive_paintings.network.NetworkHandler;
import net.conczin.immersive_paintings.network.payload.c2s.ImageRequestPayload;
import net.conczin.immersive_paintings.Painting.Size;
import net.conczin.immersive_paintings.registry.Config;
import net.conczin.immersive_paintings.util.Cache;
import net.conczin.immersive_paintings.util.ImageManipulations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

public class ClientPaintingManager {
    private static final Map<Identifier, Painting> paintings = Collections.synchronizedMap(new HashMap<>());

    private static final Map<Identifier, Map<Size, Identifier>> textureMap = Collections.synchronizedMap(new HashMap<>());

    private static final Set<String> requested = Collections.synchronizedSet(new HashSet<>());

    private static boolean paintingsWereHidden;

    // We don't need to cache entries in memory on the client, the value is always immediately registered as a texture
    private static final ClientCache paintingCache = new ClientCache(0);

    private final static ExecutorService service = Executors.newFixedThreadPool(2);

    private static boolean canUpload;
    private static boolean canModerate;

    /**
     * @return whether the permissions changed
     */
    public static boolean setPermissions(boolean canUpload, boolean canModerate) {
        boolean changed = ClientPaintingManager.canUpload != canUpload || ClientPaintingManager.canModerate != canModerate;
        ClientPaintingManager.canUpload = canUpload;
        ClientPaintingManager.canModerate = canModerate;
        return changed;
    }

    public static boolean canUpload() {
        return canUpload;
    }

    public static boolean canModerate() {
        return canModerate;
    }

    public static void newTexture(Identifier location, BufferedImage data) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> minecraft.getTextureManager().registerProvider(location, new TextureProvider2d() {
            @Override
            public TextureContents prepareState(ResourceManager resources, Identifier id) {
                // The texture manager closes these contents after each upload, including reloads.
                return new TextureContents(ImageManipulations.bufferedToNative(data), null);
            }
        }));
    }

    public static Map<Identifier, Painting> getPaintings() {
        return paintings;
    }

    public static Optional<Painting> getPainting(Identifier identifier) {
        return Optional.ofNullable(paintings.get(identifier));
    }

    public static boolean arePaintingsHidden() {
        boolean hidden = !Config.CLIENT.loadPaintings && !Minecraft.getInstance().hasSingleplayerServer();
        if (hidden && !paintingsWereHidden) {
            requested.clear();
        }

        paintingsWereHidden = hidden;
        return hidden;
    }

    private static String textureIdentifier(Identifier identifier, Size size) {
        if (size == Size.FULL)
            return identifier.getPath();
        return identifier.getPath() + "_" + size.name().toLowerCase();
    }

    private static boolean shouldCachePainting(Identifier identifier) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.hasSingleplayerServer() || Config.CLIENT.cacheOtherPlayersPaintings ||
                minecraft.player != null && getPainting(identifier).map(p -> p.authorUUID().equals(minecraft.player.getUUID())).orElse(false);
    }

    private static void setImageRequest(Identifier identifier, boolean thumbnail, boolean delete) {
        String id = textureIdentifier(identifier, thumbnail ? Size.THUMBNAIL : Size.FULL);
        if (requested.contains(id) == delete) {
            if (delete) {
                requested.remove(id);
            } else {
                requested.add(id);
                NetworkHandler.Client.sendToServer(new ImageRequestPayload(identifier, thumbnail));
            }
        }
    }

    // By this point an image with size "size" will exist, validate any NSFW settings before returning
    private static Identifier getOrNSFW(Map<Size, Identifier> mapping, Identifier identifier, Size size) {
        if (Config.CLIENT.showNSFWPaintings)
            return mapping.get(size);

        Painting p = paintings.get(identifier);
        if (!p.has(Painting.Flag.NSFW))
            return mapping.get(size);

        if (mapping.containsKey(Size.NSFW))
            return mapping.get(Size.NSFW);

        // If it's not loaded we need to scale from a thumbnail specifically
        if (!mapping.containsKey(Size.THUMBNAIL)) {
            setImageRequest(identifier, true, false);
            return Painting.DEFAULT_IDENTIFIER;
        }

        Optional<BufferedImage> image = paintingCache.get(textureIdentifier(identifier, Size.THUMBNAIL), shouldCachePainting(identifier));
        image.ifPresent(bufferedImage -> registerImageType(identifier, bufferedImage, Size.NSFW, Size.NSFW, false));
        return Painting.DEFAULT_IDENTIFIER;
    }

    public static Identifier getImageIdentifier(Identifier identifier, Size size) {
        if (arePaintingsHidden())
            return Painting.DEFAULT_IDENTIFIER;


        if (!paintings.containsKey(identifier))
            return Painting.DEFAULT_IDENTIFIER;

        Map<Size, Identifier> mapping = textureMap.get(identifier);

        if (mapping == null) {
            // Attempt to get the thumbnail first so there's at least something displayed
            setImageRequest(identifier, true, false);

            if (size != Size.THUMBNAIL)
                setImageRequest(identifier, false, false);

            return Painting.DEFAULT_IDENTIFIER;
        } else if (!mapping.containsKey(size)) {
            boolean isThumbnail = (size == Size.THUMBNAIL);

            // Request the full image and attempt to temporarily use a thumbnail identifier until it's ready
            setImageRequest(identifier, isThumbnail, false);

            if (!isThumbnail && mapping.containsKey(Size.THUMBNAIL)) {
                return getOrNSFW(mapping, identifier, Size.THUMBNAIL);
            }

            return Painting.DEFAULT_IDENTIFIER;
        }

        return getOrNSFW(mapping, identifier, size);
    }

    public static void registerPainting(Identifier identifier, Painting painting) {
        String fullId = textureIdentifier(identifier, Size.FULL);
        String thumbId = textureIdentifier(identifier, Size.THUMBNAIL);

        paintings.put(identifier, painting);

        if (arePaintingsHidden())
            return;

        // Set that they are being processed so we don't try to reach out to the network at the same time
        requested.add(fullId);
        requested.add(thumbId);

        // When registering a painting we need to check the user's existing cache
        // Doing this allows us to quickly load and resize any necessary cached images
        // The only two sizes that can exist on their own are FULL and THUMBNAIL, all others are generated from them
        paintingCache.get(thumbId, shouldCachePainting(identifier)).ifPresentOrElse(
            bufferedImage -> registerThumbnail(identifier, bufferedImage, true),
            () -> requested.remove(thumbId)
        );

        paintingCache.get(fullId, shouldCachePainting(identifier)).ifPresentOrElse(
            bufferedImage -> registerImage(identifier, bufferedImage, true),
            () -> requested.remove(fullId)
        );
    }

    public static void deregisterPainting(Identifier identifier) {
        if (!paintings.containsKey(identifier))
            return;

        paintings.remove(identifier);

        Map<Size, Identifier> map = textureMap.remove(identifier);
        if (map != null) {
            TextureManager manager = Minecraft.getInstance().getTextureManager();
            map.forEach((size, id) -> {
                paintingCache.delete(textureIdentifier(identifier, size));
                manager.release(id);
            });
        }
    }

    private static void registerImageType(Identifier identifier, BufferedImage fullImage, Size size, Size realSize, final boolean alreadyCached) {
        textureMap.putIfAbsent(identifier, new HashMap<>());
        Map<Size, Identifier> mapping = textureMap.get(identifier);
        boolean cache = shouldCachePainting(identifier);

        // Handle cases where an image is too small, and realSize == Size.HALF/QUARTER but size == Size.FULL
        if (mapping.containsKey(size) && size != realSize) {
            mapping.put(realSize, mapping.get(size));
            return;
        }

        service.submit(() -> {
            BufferedImage target;

            String path = textureIdentifier(identifier, realSize);
            Optional<BufferedImage> img = paintingCache.get(path, cache);
            if (img.isPresent()) {
                target = img.get();
            } else {
                if (realSize == Size.THUMBNAIL) {
                    target = fullImage;
                } else {
                    target = ImageManipulations.resizeImage(fullImage, size);
                }

                if (!alreadyCached)
                    paintingCache.set(path, target, cache);
            }

            Identifier name = ImmersivePaintings.locate(path);
            newTexture(name, target);
            mapping.put(realSize, name);

            if (size == Size.THUMBNAIL && Minecraft.getInstance().gui.screen() instanceof ImmersivePaintingScreen screen)
                screen.updateWidget(identifier);
        });
    }

    public static void registerThumbnail(Identifier identifier, BufferedImage image, boolean alreadyCached) {
        if (arePaintingsHidden()) return;


        registerImageType(identifier, image, Size.THUMBNAIL, Size.THUMBNAIL, alreadyCached);
        setImageRequest(identifier, true, true);
    }

    // TODO: for datapacks, use FULL for all sizes that aren't thumbnail
    public static void registerImage(Identifier identifier, BufferedImage image, boolean alreadyCached) {
        if (arePaintingsHidden()) return;


        if (!paintings.containsKey(identifier) && !alreadyCached) {
            ImmersivePaintings.LOGGER.error("no existing painting record for identifier {}", identifier);
            return;
        }

        if (textureMap.containsKey(identifier))
            // Check needs to account for a thumbnail loading before the full-sized image
            if (textureMap.get(identifier).containsKey(Size.FULL))
                return;

        Painting painting = paintings.get(identifier);

        int res = Math.max(painting.width(), painting.height()) * painting.resolution();
        registerImageType(identifier, image, Size.FULL, Size.FULL, alreadyCached);

        Size halfSize = res / 2 < Config.CLIENT.lodResolutionMinimum ? Size.FULL : Size.HALF;
        registerImageType(identifier, image, halfSize, Size.HALF, alreadyCached);

        Size quarterSize = res / 4 < Config.CLIENT.lodResolutionMinimum ? halfSize : Size.QUARTER;
        registerImageType(identifier, image, quarterSize, Size.QUARTER, alreadyCached);

        setImageRequest(identifier, false, true);
    }

    private static class ClientCache extends Cache<String, BufferedImage> {
        public ClientCache(int maxEntries) {
            super(maxEntries);
        }

        @Override
        public String getCachePath(String key) {
            return key + ".png";
        }

        @Override
        public BufferedImage decode(byte[] bytes) {
            try {
                return ImageManipulations.decode(bytes);
            } catch (IOException e) {
                ImmersivePaintings.LOGGER.error("could not read image from client cache", e);
            }
            return null;
        }

        @Override
        public byte[] encode(BufferedImage image) {
            try {
                return ImageManipulations.encode(image);
            } catch (IOException e) {
                ImmersivePaintings.LOGGER.error("could not write image to client cache", e);
            }
            return null;
        }
    }
}
