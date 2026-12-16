package vcrelay.client.features.modules.client;

import vcrelay.client.VCClient;
import vcrelay.client.event.impl.ClientEvent;
import vcrelay.client.event.system.Subscribe;
import vcrelay.client.features.commands.Command;
import vcrelay.client.features.gui.ClickGui;
import vcrelay.client.features.modules.Module;
import vcrelay.client.features.settings.Setting;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

import static vcrelay.client.features.commands.MessageSignatures.GENERAL;

public class ClickGuiModule extends Module {
    private static ClickGuiModule INSTANCE;

    public final Setting<String> prefix = str("Prefix", ".");
    public final Setting<Color> color = color("Color", 0, 0, 255, 180);
    public final Setting<Color> topColor = color("TopColor", 0, 0, 150, 240);
    public final Setting<Boolean> rainbow = bool("Rainbow", false);
    public final Setting<Integer> rainbowHue = num("Delay", 240, 0, 600);
    public final Setting<Float> rainbowBrightness = num("Brightness", 150.0f, 1.0f, 255.0f);
    public final Setting<Float> rainbowSaturation = num("Saturation", 150.0f, 1.0f, 255.0f);

    public ClickGuiModule() {
        super("ClickGui", "Opens the ClickGui", Module.Category.CLIENT);
        setBind(GLFW.GLFW_KEY_RIGHT_SHIFT);
        rainbowHue.setVisibility(v -> rainbow.getValue());
        rainbowBrightness.setVisibility(v -> rainbow.getValue());
        rainbowSaturation.setVisibility(v -> rainbow.getValue());
        INSTANCE = this;
    }

    @Subscribe
    public void onSettingChange(ClientEvent event) {
        if (event.getType() == ClientEvent.Type.SETTING_UPDATE && event.getSetting().getFeature().equals(this)) {
            if (event.getSetting().equals(this.prefix)) {
                VCClient.commandManager.setCommandPrefix(this.prefix.getPlannedValue());
                Command.sendMessage("Prefix set to {global} %s", GENERAL, VCClient.commandManager.getCommandPrefix());
            }
            if (event.getSetting().equals(this.color)) {
                VCClient.colorManager.setColor(this.color.getPlannedValue());
            }
        }
    }

    @Override
    public void onEnable() {
        if (nullCheck()) {
            return;
        }
        mc.setScreen(ClickGui.getClickGui());
    }

    @Override
    public void onLoad() {
        VCClient.colorManager.setColor(this.color.getValue());
        VCClient.commandManager.setCommandPrefix(this.prefix.getValue());
    }

    @Override
    public void onTick() {
        if (!(ClickGuiModule.mc.screen instanceof ClickGui)) {
            this.disable();
        }
    }

    public static ClickGuiModule getInstance() {
        return INSTANCE;
    }
}