package vcrelay.client.features.commands.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import vcrelay.client.VCClient;
import vcrelay.client.features.commands.Command;
import vcrelay.client.features.modules.voice.VoiceChatModule;
import vcrelay.client.features.settings.Setting;
import vcrelay.client.manager.CommandManager;
import vcrelay.client.util.chat.ChatUtil;
import vcrelay.client.voice.VoiceClient;
import vcrelay.client.voice.VoiceConfig;
import vcrelay.client.voice.audio.AudioDevices;
import vcrelay.client.voice.relay.SafeText;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.word;

public class VoiceCommand extends Command {
    public VoiceCommand() {
        super("vc", "voice");
        setDescription("Voice chat status, per-player volume and audio devices");
    }

    @Override
    public void createArgumentBuilder(LiteralArgumentBuilder<CommandManager> builder) {
        builder.executes(ctx -> status())
                .then(literal("status").executes(ctx -> status()))
                .then(literal("debug").executes(ctx -> debug()))
                .then(literal("mute").then(argument("player", word())
                        .executes(ctx -> playerVolume(getString(ctx, "player"), 0))))
                .then(literal("unmute").then(argument("player", word())
                        .executes(ctx -> playerVolume(getString(ctx, "player"), 100))))
                .then(literal("volume").then(argument("player", word())
                        .then(argument("percent", integer(0, 200))
                                .executes(ctx -> playerVolume(getString(ctx, "player"), getInteger(ctx, "percent"))))))
                .then(literal("mics").executes(ctx ->
                        list("microphones", AudioDevices.microphones(), module().microphone.getValue())))
                .then(literal("mic")
                        .then(literal("default").executes(ctx -> device(module().microphone, "", "microphone")))
                        .then(argument("n", integer(1)).executes(ctx ->
                                pick(AudioDevices.microphones(), getInteger(ctx, "n"), module().microphone, "microphone"))))
                .then(literal("speakers").executes(ctx ->
                        list("speakers", AudioDevices.speakers(), module().speaker.getValue())))
                .then(literal("speaker")
                        .then(literal("default").executes(ctx -> device(module().speaker, "", "speaker")))
                        .then(argument("n", integer(1)).executes(ctx ->
                                pick(AudioDevices.speakers(), getInteger(ctx, "n"), module().speaker, "speaker"))))
                .then(literal("reconnect").executes(ctx -> {
                    if (module().isDisabled()) return line("turn the VoiceChat module on first", true);
                    voice().reconnect();
                    return line("reconnecting voice", false);
                }));
    }

    private static VoiceChatModule module() {
        return VCClient.moduleManager.getModuleByClass(VoiceChatModule.class);
    }

    private static VoiceClient voice() {
        return VCClient.voiceManager.client();
    }

    // why you can or can't be heard, why each player can or can't be heard, and this PC's clock against the relay's
    private static int debug() {
        if (module().isDisabled()) {
            return line("voice chat is off: turn on the VoiceChat module (Voice tab)", false);
        }
        voice().debug((text, problem) -> mc.execute(() -> line(text, problem)));
        return NO_OP;
    }

    private static int status() {
        VoiceChatModule module = module();
        VoiceClient voice = voice();
        VoiceConfig config = VCClient.voiceManager.config();
        if (module.isDisabled()) {
            return line("voice chat is off: turn on the VoiceChat module (Voice tab)", false);
        }
        VoiceClient.Status status = voice.status();
        line("relay " + voice.relayHost() + ": " + status.name().toLowerCase(Locale.ROOT).replace('_', ' ')
                + (status == VoiceClient.Status.CONNECTED ? " (" + voice.voiceServer() + ")" : ""), false);
        String mode = module.talkMode.getValue() == VoiceChatModule.TalkMode.PUSH_TO_TALK
                ? "push to talk (" + module.pushToTalk.getValue() + ")"
                : "open mic, " + Math.round(module.threshold.getValue()) + " dB";
        line("mode " + mode + (module.muted.getValue() ? ", muted" : "") + (module.deafened.getValue() ? ", deafened" : "")
                + (module.friendsOnly.getValue() ? ", friends only" : ""), false);
        if (voice.micRunning()) {
            line("mic level " + Math.round(voice.micLevelDb()) + " dB, mic " + module.micVolume.getValue()
                    + "%, volume " + module.volume.getValue() + "%", false);
        }
        int muted = config.mutedPlayers();
        if (muted > 0) {
            line(muted + " player" + (muted == 1 ? "" : "s") + " muted (.vc unmute <player>)", false);
        }
        line("mic: " + deviceName(module.microphone.getValue()) + "  speaker: " + deviceName(module.speaker.getValue()), false);
        String problem = voice.problem();
        if (problem != null) {
            line("problem: " + problem, true);
        }
        return NO_OP;
    }

    private static int playerVolume(String name, int percent) {
        UUID id = voice().findPlayer(name);
        if (id == null) {
            return line("no player called " + name + " nearby", true);
        }
        VCClient.voiceManager.config().setPlayerVolume(id, percent / 100.0);
        VCClient.configManager.save();
        String shown = voice().nameOf(id);
        return line(percent == 0 ? shown + " muted" : percent == 100 ? shown + " at normal volume"
                : shown + " at " + percent + "%", false);
    }

    private static int list(String what, List<String> names, String current) {
        if (names.isEmpty()) {
            return line("no " + what + " found", true);
        }
        line(what + " (use the number):", false);
        for (int i = 0; i < names.size(); i++) {
            String mark = names.get(i).equals(current) ? "  <- selected" : "";
            line("  " + (i + 1) + ". " + names.get(i) + mark, false);
        }
        return NO_OP;
    }

    private static int pick(List<String> names, int n, Setting<String> setting, String what) {
        if (n > names.size()) {
            return line("no " + what + " #" + n + ", see .vc " + what + "s", true);
        }
        return device(setting, names.get(n - 1), what);
    }

    private static int device(Setting<String> setting, String name, String what) {
        setting.setValue(name);
        return line(what + ": " + deviceName(name), false);
    }

    private static String deviceName(String name) {
        return name == null || name.isBlank() ? "system default" : name;
    }

    private static int line(String text, boolean error) {
        if (mc.player != null) {
            mc.player.displayClientMessage(ChatUtil.withPrefix(Component.literal(SafeText.clean(text, 200))
                    .withStyle(error ? ChatFormatting.RED : ChatFormatting.WHITE)), false);
        }
        return NO_OP;
    }
}
