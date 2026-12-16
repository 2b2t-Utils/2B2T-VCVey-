package vcrelay.client.ducks.render;

import net.minecraft.client.GuiMessage;
import net.minecraft.network.chat.MessageSignature;

public interface IChatComponent {
    void vc2b2t$addMessage(GuiMessage message);
    void vc2b2t$removeMessage(MessageSignature signature);
}