package immersive_paintings;

import com.google.common.collect.Iterables;
import immersive_paintings.cobalt.network.NetworkHandler;
import immersive_paintings.network.s2c.PaintingListMessage;
import immersive_paintings.resources.ServerPaintingManager;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashSet;
import java.util.Set;

public class ServerDataManager {
    public static final Set<Integer> sent = new HashSet<>();

    public static void playerLoggedOff(ServerPlayerEntity player) {
        sent.remove(player.getId());
    }

    public static void playerRequestedImages(ServerPlayerEntity player) {
        if (!sent.contains(player.getId())) {
            NetworkHandler.sendToPlayer(new PaintingListMessage(), player);
            Iterables.partition(Iterables.concat(
                    ServerPaintingManager.getDatapackPaintings().entrySet(),
                    ServerPaintingManager.get().getCustomServerPaintings().entrySet()
            ), 100).forEach(batch -> NetworkHandler.sendToPlayer(new PaintingListMessage(batch), player));
            sent.add(player.getId());
        }
    }
}
