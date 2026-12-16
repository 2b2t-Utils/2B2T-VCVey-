package vcrelay.client.voice;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import vcrelay.client.VCClient;
import vcrelay.client.util.BuildConfig;
import vcrelay.client.util.traits.Jsonable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VoiceManager implements Jsonable {
    private final VoiceConfig config = new VoiceConfig();
    private VoiceClient client;

    public void init() {
        client = new VoiceClient(config, new McBridge(config), BuildConfig.NAME + "/" + BuildConfig.VERSION);

        ClientPlayConnectionEvents.INIT.register((handler, mc) -> client.onSessionStart());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> client.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> client.onDisconnect());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> client.shutdown());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            vcrelay.client.features.modules.voice.VoiceChatModule module =
                    VCClient.moduleManager == null ? null
                            : VCClient.moduleManager.getModuleByClass(vcrelay.client.features.modules.voice.VoiceChatModule.class);
            if (client.active() && module != null && !module.isEnabled()) {
                client.setActive(false);
            }
            if (mc.player == null || mc.screen != null) {
                client.setPushToTalk(false);
                client.setWhisperKey(false);
            }
            if (client.active()) {
                client.onTick();
            }
        });

        VCClient.configManager.addConfig(this);
    }

    public VoiceConfig config() {
        return config;
    }

    public VoiceClient client() {
        return client;
    }

    @Override
    public JsonElement toJson() {
        JsonObject root = new JsonObject();
        JsonObject volumes = new JsonObject();
        config.playerVolumes().forEach((id, volume) -> volumes.addProperty(id.toString(), Math.round(volume * 100)));
        root.add("playerVolumes", volumes);
        return root;
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element == null || !element.isJsonObject()) return;
        JsonElement volumes = element.getAsJsonObject().get("playerVolumes");
        if (volumes == null || !volumes.isJsonObject()) return;
        Map<UUID, Float> loaded = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : volumes.getAsJsonObject().entrySet()) {
            try {
                int percent = e.getValue().getAsInt();
                loaded.put(UUID.fromString(e.getKey()), Math.max(0, Math.min(200, percent)) / 100f);
            } catch (RuntimeException ignored) {
                // skip a malformed entry
            }
        }
        config.loadPlayerVolumes(loaded);
    }

    @Override
    public String getFileName() {
        return "voice.json";
    }
}
