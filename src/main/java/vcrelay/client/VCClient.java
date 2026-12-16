package vcrelay.client;

import vcrelay.client.manager.*;
import vcrelay.client.voice.VoiceManager;
import vcrelay.client.util.BuildConfig;
import vcrelay.client.util.TextUtil;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class VCClient implements ModInitializer, ClientModInitializer {
    public static final Logger LOGGER = LogManager.getLogger("2b2tVC");
    public static ColorManager colorManager;
    public static EventManager eventManager;
    public static CommandManager commandManager;
    public static FriendManager friendManager;
    public static VoiceManager voiceManager;
    public static ModuleManager moduleManager;
    public static ConfigManager configManager;

    @Override
    public void onInitialize() {
        LOGGER.info("Pre-initializing {} v{}",
                BuildConfig.NAME, BuildConfig.VERSION);
        configManager = new ConfigManager();
        eventManager = new EventManager();
        friendManager = new FriendManager();
        colorManager = new ColorManager();
        commandManager = new CommandManager();
        moduleManager = new ModuleManager();
        voiceManager = new VoiceManager();

        TextUtil.init();
    }

    @Override
    public void onInitializeClient() {
        LOGGER.info("Initializing {}", BuildConfig.NAME);

        long startTime = System.nanoTime();

        eventManager.init();
        commandManager.init();
        moduleManager.init();
        friendManager.init();
        voiceManager.init();

        configManager.load();
        colorManager.init();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> configManager.save()));

        long endTime = System.nanoTime();

        LOGGER.info("Initialized {} in {}ms",
                BuildConfig.NAME, (endTime - startTime) / 1000000.0);
    }
}
