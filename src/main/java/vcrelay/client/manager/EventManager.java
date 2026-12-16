package vcrelay.client.manager;

import vcrelay.client.VCClient;
import vcrelay.client.event.impl.entity.player.TickEvent;
import vcrelay.client.event.impl.input.KeyInputEvent;
import vcrelay.client.event.impl.input.MouseInputEvent;
import vcrelay.client.event.impl.network.ChatEvent;
import vcrelay.client.event.impl.render.Render2DEvent;
import vcrelay.client.event.system.Subscribe;
import vcrelay.client.features.Feature;

public class EventManager extends Feature {
    public void init() {
        EVENT_BUS.register(this);
    }

    public void onUnload() {
        EVENT_BUS.unregister(this);
    }

    @Subscribe
    public void onTick(TickEvent.Post event) {
        if (nullCheck())
            return;
        VCClient.moduleManager.onTick();
    }

    @Subscribe
    public void onRenderGameOverlayEvent(Render2DEvent event) {
        VCClient.moduleManager.onRender2D(event);
    }

    @Subscribe
    public void onKeyInput(KeyInputEvent event) {
        VCClient.moduleManager.onKeyPressed(event.getKey());
    }

    @Subscribe
    public void onMouseInput(MouseInputEvent event) {
        if (event.getAction() == 1) {
            VCClient.moduleManager.onMouseClicked(event.getButton());
        }
    }

    @Subscribe
    public void onChatSent(ChatEvent event) {
        String message = event.getMessage();
        if (!message.startsWith(VCClient.commandManager.getCommandPrefix())) {
            return;
        }
        event.cancel();
        VCClient.commandManager.onChatSent(message);
    }
}
