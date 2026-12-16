package vcrelay.client.features.modules.client;

import vcrelay.client.features.gui.HudEditorScreen;
import vcrelay.client.features.modules.Module;

public class HudEditorModule extends Module {
    public HudEditorModule() {
        super("HudEditor", "Edit HUD element positions", Category.CLIENT);
    }

    @Override
    public void onEnable() {
        if (nullCheck()) {
            disable();
            return;
        }
        HudEditorScreen.open(mc.screen);
        disable();
    }
}

