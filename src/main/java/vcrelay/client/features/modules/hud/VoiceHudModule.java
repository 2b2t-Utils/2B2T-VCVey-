package vcrelay.client.features.modules.hud;

import vcrelay.client.VCClient;
import vcrelay.client.event.impl.render.Render2DEvent;
import vcrelay.client.features.gui.HudEditorScreen;
import vcrelay.client.features.modules.client.HudModule;
import vcrelay.client.features.modules.voice.VoiceChatModule;
import vcrelay.client.features.settings.Setting;
import vcrelay.client.voice.VoiceClient;
import vcrelay.client.voice.ui.McCanvas;
import vcrelay.client.voice.ui.VoiceHud;

public class VoiceHudModule extends HudModule {
    public enum Font { ARIAL, VANILLA }

    public final Setting<Font> font = register(new Setting<>("Font", Font.ARIAL,
            "Arial from your system fonts (like the VC Mod), or the vanilla font"));

    private final McCanvas canvas = new McCanvas();
    private VoiceHud hud;

    public VoiceHudModule() {
        super("VoiceHud", "The voice panel: status and who's talking", 100, 13, 0.004f, 0.006f);
        enable();
    }

    @Override
    protected void render(Render2DEvent e) {
        super.render(e);
        VoiceChatModule module = VCClient.moduleManager.getModuleByClass(VoiceChatModule.class);
        VoiceClient voice = VCClient.voiceManager.client();
        if (module == null || voice == null) return;

        boolean live = voice.active() && voice.status() != VoiceClient.Status.OFF; // what voice is doing, not a flag
        if (!live && !(mc.screen instanceof HudEditorScreen)) return;
        if (hud == null) {
            hud = new VoiceHud(voice, () -> font.getValue() == Font.ARIAL);
        }

        int scale = Math.max(1, mc.getWindow().getGuiScale());
        int x = Math.round(getX() * scale);
        int y = Math.round(getY() * scale);
        int[][] size = new int[1][];
        canvas.frame(e.getContext(), () -> size[0] = hud.render(canvas, x, y, !live));
        if (size[0] != null) {
            setWidth(size[0][0] / (float) scale);
            setHeight(size[0][1] / (float) scale);
        }
    }
}
