package io.github.sbobicus.socialsupper.listeners;

import dev.geco.gsit.api.event.EntitySitEvent;
import dev.geco.gsit.api.event.EntityStopSitEvent;

import io.github.sbobicus.socialsupper.SocialSupperPlugin;
import io.github.sbobicus.socialsupper.feast.FeastManager;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class FeastSeatListener implements Listener {

    private final FeastManager feastManager;

    public FeastSeatListener(SocialSupperPlugin plugin) {
        this.feastManager = plugin.getFeastManager();
    }

    @EventHandler
    public void onEntitySit(EntitySitEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        long now = System.currentTimeMillis();
        feastManager.handleSit(player, now);
    }

    @EventHandler
    public void onEntityStopSit(EntityStopSitEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        long now = System.currentTimeMillis();
        feastManager.handleStand(player, now);
    }
}

