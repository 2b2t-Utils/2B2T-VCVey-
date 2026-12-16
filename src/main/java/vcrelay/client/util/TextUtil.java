package vcrelay.client.util;

import dev.cattyn.catformat.CatFormat;
import dev.cattyn.catformat.fabric.FabricCatFormat;
import vcrelay.client.VCClient;
import net.minecraft.network.chat.MutableComponent;

public final class TextUtil {
    private static CatFormat<MutableComponent> formatter;

    private TextUtil() {
        throw new AssertionError("Can't create an instance of utility class");
    }

    public static void init() {
        if (formatter != null) throw new IllegalStateException("Formatter is already initialized");
        formatter = new FabricCatFormat(true);
        initColors();
    }

    public static MutableComponent text(String content, Object... obj) {
        try {
            if (obj == null || obj.length == 0) {
                return formatter.format(content);
            }
            return formatter.format(content, obj);
        } catch (RuntimeException e) {
            String plain;
            try {
                plain = obj == null || obj.length == 0 ? content : String.format(content, obj);
            } catch (RuntimeException formatFailed) {
                plain = content;
            }
            return net.minecraft.network.chat.Component.literal(plain.replaceAll("\\{[a-z_]+}", ""));
        }
    }

    public static CatFormat<MutableComponent> getFormatter() {
        return formatter;
    }

    private static void initColors() {
        formatter.add("global", () -> VCClient.colorManager.getColorAsInt());
    }
}
