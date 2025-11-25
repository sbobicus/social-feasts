package io.github.sbobicus.socialsupper.listeners;

import io.github.sbobicus.socialsupper.SocialSupperPlugin;
import io.github.sbobicus.socialsupper.feast.FeastManager;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class FeastConnectionListener implements Listener {

    private final FeastManager feastManager;

    public FeastConnectionListener(SocialSupperPlugin plugin) {
        this.feastManager = plugin.getFeastManager();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        feastManager.handleQuit(player, now);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        feastManager.handleJoin(player, now);
    }
}

