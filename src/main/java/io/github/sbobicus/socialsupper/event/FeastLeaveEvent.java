package io.github.sbobicus.socialsupper.event;

import io.github.sbobicus.socialsupper.feast.FeastSession;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class FeastLeaveEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final FeastSession feast;
    private boolean cancelled;

    public FeastLeaveEvent(Player player, FeastSession feast) {
        this.player = player;
        this.feast = feast;
    }

    public Player getPlayer() { return player; }
    public FeastSession getFeast() { return feast; }

    @Override
    public HandlerList getHandlers() { return handlers; }
    public static HandlerList getHandlerList() { return handlers; }
}
