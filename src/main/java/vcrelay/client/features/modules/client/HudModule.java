package vcrelay.client.features.modules.client;

import vcrelay.client.VCClient;
import vcrelay.client.event.impl.input.MouseInputEvent;
import vcrelay.client.event.impl.render.Render2DEvent;
import vcrelay.client.event.system.Subscribe;
import vcrelay.client.features.gui.HudEditorScreen;
import vcrelay.client.features.modules.Module;
import vcrelay.client.features.settings.Setting;
import vcrelay.client.util.render.RenderUtil;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Vector2f;

public abstract class HudModule extends Module {
    public final Setting<Vector2f> pos;

    private float dragX, dragY, width, height;
    private boolean dragging, button;

    public HudModule(String name, String description, float width, float height) {
        this(name, description, width, height, 0.5f, 0.5f);
    }

    public HudModule(String name, String description, float width, float height, float x, float y) {
        super(name, description, Category.HUD);
        this.pos = vec2f("Position", x, y);
        this.width = width;
        this.height = height;
    }

    public float getX() {
        return mc.getWindow().getGuiScaledWidth() * pos.getValue().x();
    }

    public float getY() {
        float heightWithChat = mc.getWindow().getGuiScaledHeight() - 14;
        float baseY = mc.getWindow().getGuiScaledHeight() * pos.getValue().y();
        float combined = baseY + getHeight();

        if (mc.screen instanceof ChatScreen) {
            baseY = Math.min(combined, heightWithChat) - getHeight();
        }
        return baseY;
    }

    @Subscribe
    public void onRender2DHud(Render2DEvent e) {
        render(e);
    }

    @Subscribe
    public void onMouse(MouseInputEvent e) {
        if (!(mc.screen instanceof HudEditorScreen) || nullCheck()) return;

        if (e.getAction() == 0) {
            button = false;
            dragging = false;
            HudEditorScreen.getInstance().currentDragging = null;
        }

        if (e.getAction() == 1 && isHovering()) {
            button = true;
        }
    }

    protected void render(Render2DEvent e) {
        if (!(mc.screen instanceof HudEditorScreen) || nullCheck()) return;

        float x = getX();
        float y = getY();

        if (button) {
            if (!dragging && isHovering() && HudEditorScreen.getInstance().currentDragging == null) {
                dragX = getMouseX() - x;
                dragY = getMouseY() - y;
                dragging = true;
                HudEditorScreen.getInstance().currentDragging = this;
            }

            if (dragging) {
                float finalX = Math.min(Math.max(getMouseX() - dragX, 0),
                        mc.getWindow().getGuiScaledWidth() - width);
                float finalY = Math.min(Math.max(getMouseY() - dragY, 0),
                        mc.getWindow().getGuiScaledHeight() - height);

                pos.setValue(new Vector2f(finalX, finalY)
                        .div(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
            }
        } else {
            dragging = false;
        }

        boolean shouldDrawDescription = isHovering() && !HudEditorScreen.getInstance().anyHover;
        if (HudEditorScreen.getInstance().currentDragging != null) {
            shouldDrawDescription = HudEditorScreen.getInstance().currentDragging == this;
        }

        if (shouldDrawDescription) {
            int textWidth = mc.font.width(getName());
            int textHeight = mc.font.lineHeight;
            float textX = x + width + 5;
            if (textX + textWidth > mc.getWindow().getGuiScaledWidth()) {
                textX = x - 5 - textWidth;
            }
            e.getContext().drawString(mc.font, getName(),
                    (int) textX, (int) (y + height / 2f - textHeight / 2f), -1);
            HudEditorScreen.getInstance().anyHover = true;
        }

        RenderUtil.rect(e.getContext(),
                x - 1, y - 1, x + width + 1, y + height + 1,
                VCClient.colorManager.getColor().getRGB(), 1.0f);
    }

    public int getMouseX() {
        return (int) (mc.mouseHandler.xpos() / mc.getWindow().getGuiScale());
    }

    public int getMouseY() {
        return (int) (mc.mouseHandler.ypos() / mc.getWindow().getGuiScale());
    }

    public void setBounds(float x, float y, float width, float height) {
        this.width = width;
        this.height = height;
        pos.setValue(new Vector2f(x, y)
                .div(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
    }

    public boolean isHovering() {
        float x = getX();
        float y = getY();
        int mouseX = getMouseX();
        int mouseY = getMouseY();

        return mouseX >= x - 1 && mouseX <= x + width + 1 &&
                mouseY >= y - 1 && mouseY <= y + height + 1;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public void setWidth(float width) {
        this.width = width;
    }

    public void setHeight(float height) {
        this.height = height;
    }
}
