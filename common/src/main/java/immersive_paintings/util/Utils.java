package immersive_paintings.util;

import immersive_paintings.Config;
import net.minecraft.util.Identifier;
import org.apache.logging.log4j.util.TriConsumer;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public class Utils {
    private static final Pattern NON_ASCII = Pattern.compile("[^\\x00-\\x7F]");
    private static final int MAX_FILE_NAME_LENGTH = 255 - ".png".length();

    public static String lastSplit(String string, String sep) {
        return string.substring(string.lastIndexOf(sep) + 1);
    }

    public static String firstSplit(String string, String sep) {
        int i = string.lastIndexOf(sep);
        if (i < 0) {
            return string;
        } else {
            return string.substring(0, i);
        }
    }

    public static String identifierToTranslation(Identifier identifier) {
        return firstSplit(lastSplit(identifier.getPath(), "/"), ".");
    }

    public static void processByteArrayInChunks(byte[] is, TriConsumer<byte[], Integer, Integer> consumer) {
        int splits = (int) Math.ceil((double) is.length / Config.getInstance().packetSize);
        int split = 0;
        for (int i = 0; i < is.length; i += Config.getInstance().packetSize) {
            byte[] ints = Arrays.copyOfRange(is, i, Math.min(is.length, i + Config.getInstance().packetSize));
            consumer.accept(ints, split, splits);
            split++;
        }
    }

    public static String escapeString(String string) {
        String escaped = NON_ASCII.matcher(string.toLowerCase(Locale.ROOT))
                .replaceAll(c -> String.format("u%04x", c.group().codePointAt(0)))
                .replaceAll("[^a-z\\d_.-]", "");

        // Nothing left to tell names apart, or too long to be saved
        if (escaped.isEmpty() || escaped.length() > MAX_FILE_NAME_LENGTH) {
            return UUID.nameUUIDFromBytes(string.getBytes(StandardCharsets.UTF_8)).toString();
        }
        return escaped;
    }
}
