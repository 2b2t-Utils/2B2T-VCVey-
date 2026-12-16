package vcrelay.client.features.modules.voice;

import net.minecraft.ChatFormatting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import vcrelay.client.VCClient;
import vcrelay.client.event.impl.input.KeyInputEvent;
import vcrelay.client.event.impl.input.MouseInputEvent;
import vcrelay.client.event.system.Subscribe;
import vcrelay.client.features.modules.Module;
import vcrelay.client.features.settings.Bind;
import vcrelay.client.features.settings.Setting;
import vcrelay.client.voice.VoiceClient;
import vcrelay.client.voice.VoiceConfig;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class VoiceChatModule extends Module {
    public enum TalkMode { PUSH_TO_TALK, OPEN_MIC }

    public final Setting<TalkMode> talkMode = register(new Setting<>("TalkMode", TalkMode.PUSH_TO_TALK,
            "Push to talk: hold a key to talk. Open mic: transmits whenever your mic hears you."));
    public final Setting<Bind> pushToTalk = register(new Setting<>("PushToTalk", new Bind(GLFW.GLFW_KEY_V),
            "Hold to talk"));
    public final Setting<Float> threshold = register(new Setting<>("Threshold", -45f, -90f, 0f,
            "Open mic opens above this level, in dB. Lower = more sensitive."));
    public final Setting<Bind> whisper = register(new Setting<>("Whisper", new Bind(GLFW.GLFW_KEY_B),
            "Hold to talk at whisper range (24 blocks), in either mode"));
    public final Setting<Integer> micVolume = register(new Setting<>("MicVolume", 100, 0, 400,
            "Microphone gain, in percent"));
    public final Setting<Integer> volume = register(new Setting<>("Volume", 100, 0, 200,
            "Volume of everyone you hear, in percent"));
    public final Setting<Boolean> muted = register(new Setting<>("Muted", false,
            "Microphone off (the device is released)"));
    public final Setting<Bind> muteKey = register(new Setting<>("MuteKey", new Bind(GLFW.GLFW_KEY_M),
            "Toggles Muted"));
    public final Setting<Boolean> deafened = register(new Setting<>("Deafened", false,
            "You hear nobody and nobody hears you"));
    public final Setting<Bind> deafenKey = register(new Setting<>("DeafenKey", new Bind(GLFW.GLFW_KEY_N),
            "Toggles Deafened"));
    public final Setting<Boolean> stereo = register(new Setting<>("Stereo", false,
            "Pan voices left/right by where the speaker is. Off = mono, voices only get quieter with distance."));
    public final Setting<Boolean> friendsOnly = register(new Setting<>("FriendsOnly", false,
            "Only play voices of players on your friends list"));
    public final Setting<String> microphone = register(new Setting<>("Microphone", "",
            "Input device, empty = system default. Pick one with .vc mics / .vc mic <n>"));
    public final Setting<String> speaker = register(new Setting<>("Speaker", "",
            "Output device, empty = system default. Pick one with .vc speakers / .vc speaker <n>"));
    public final Setting<Boolean> statusMessages = register(new Setting<>("StatusMessages", true,
            "Relay status lines in chat. Errors are always shown."));

    private int ticks;
    private boolean lastFriendsOnly;

    public VoiceChatModule() {
        super("VoiceChat", "Proximity voice chat on 2b2t (2b2tvc.fun relay)", Category.VOICE);
        pushToTalk.setVisibility(v -> talkMode.getValue() == TalkMode.PUSH_TO_TALK);
        threshold.setVisibility(v -> talkMode.getValue() == TalkMode.OPEN_MIC);
    }

    private static VoiceClient voice() {
        return VCClient.voiceManager.client();
    }

    @Override
    public void onEnable() {
        syncSettings();
        voice().setActive(true);
    }

    @Override
    public void onDisable() {
        VoiceClient client = voice();
        client.setPushToTalk(false);
        client.setWhisperKey(false);
        client.setActive(false);
    }

    @Override
    public void onTick() {
        syncSettings();
        boolean free = mc.screen == null;
        VoiceClient client = voice();
        client.setPushToTalk(free && talkMode.getValue() == TalkMode.PUSH_TO_TALK && pushToTalk.getValue().isDown());
        client.setWhisperKey(free && whisper.getValue().isDown());
    }

    private void syncSettings() {
        VoiceConfig config = VCClient.voiceManager.config();
        VoiceClient client = voice();
        config.activation = talkMode.getValue() == TalkMode.OPEN_MIC ? VoiceConfig.Activation.VOICE : VoiceConfig.Activation.PTT;
        config.vadThresholdDb = threshold.getValue();
        config.micGain = micVolume.getValue() / 100.0;
        config.volume = volume.getValue() / 100.0;
        config.directional = stereo.getValue();
        config.statusMessages = statusMessages.getValue();

        boolean friends = friendsOnly.getValue();
        if (friends && (!lastFriendsOnly || ++ticks % 10 == 0)) {
            refreshFriends(config);
        }
        lastFriendsOnly = friends;
        config.friendsOnly = friends;

        String mic = microphone.getValue().trim();
        String out = speaker.getValue().trim();
        if (!mic.equals(config.micDevice) || !out.equals(config.speakerDevice)) {
            config.micDevice = mic;
            config.speakerDevice = out;
            client.restartAudio();
        }
        client.setMuted(muted.getValue());
        client.setDeafened(deafened.getValue());
    }

    private void refreshFriends(VoiceConfig config) {
        Set<UUID> ids = new HashSet<>();
        if (mc.level != null) {
            for (AbstractClientPlayer player : mc.level.players()) {
                if (VCClient.friendManager.isFriend(player)) {
                    ids.add(player.getUUID());
                }
            }
        }
        config.setFriends(ids);
    }

    @Subscribe
    public void onKey(KeyInputEvent event) {
        if (mc.screen == null) {
            toggleKeys(event.getKey());
        }
    }

    @Subscribe
    public void onMouse(MouseInputEvent event) {
        if (mc.screen == null && event.getAction() == 1) {
            toggleKeys(-event.getButton() - 2);
        }
    }

    private void toggleKeys(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return;
        if (!muteKey.getValue().isEmpty() && muteKey.getValue().getKey() == key) {
            muted.setValue(!muted.getValue());
            voice().setMuted(muted.getValue());
            VCClient.configManager.save();
            actionBar(muted.getValue() ? "microphone muted" : "microphone on", muted.getValue());
        }
        if (!deafenKey.getValue().isEmpty() && deafenKey.getValue().getKey() == key) {
            deafened.setValue(!deafened.getValue());
            voice().setDeafened(deafened.getValue());
            VCClient.configManager.save();
            actionBar(deafened.getValue() ? "deafened" : "undeafened", deafened.getValue());
        }
    }

    private void actionBar(String text, boolean off) {
        if (mc.player == null) return;
        mc.player.displayClientMessage(Component.empty()
                .append(Component.literal("VC ").withColor(VCClient.colorManager.getColorAsInt()))
                .append(Component.literal(text).withStyle(off ? ChatFormatting.RED : ChatFormatting.GREEN)), true);
    }

    @Override
    public String getDisplayInfo() {
        String mode = talkMode.getValue() == TalkMode.PUSH_TO_TALK ? "PTT" : "Open";
        return switch (voice().status()) {
            case CONNECTED -> mode;
            case CONNECTING, JOINING_VOICE -> "...";
            case OFFLINE -> "Offline";
            case OFF -> null;
        };
    }
}
