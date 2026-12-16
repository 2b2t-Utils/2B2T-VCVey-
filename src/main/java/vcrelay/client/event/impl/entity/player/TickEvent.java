package vcrelay.client.event.impl.entity.player;

import vcrelay.client.event.Event;

public class TickEvent extends Event {
    public static class Post extends TickEvent { }

    public static class Pre extends TickEvent { }
}
