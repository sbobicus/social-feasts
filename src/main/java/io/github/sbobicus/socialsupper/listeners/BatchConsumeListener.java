package io.github.sbobicus.socialsupper.listeners;

import io.github.sbobicus.socialsupper.SocialSupperPlugin;

import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;
import java.util.UUID;

public class BatchConsumeListener implements Listener {

    private final NamespacedKey batchKeyTag;

    public BatchConsumeListener(SocialSupperPlugin plugin) {
        this.batchKeyTag = new NamespacedKey(plugin, "batchKey");
    }

    @EventHandler
    public void onItemConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (null == item) return;
        ItemMeta meta = item.getItemMeta();
        if (null == meta) return;
        String raw = meta.getPersistentDataContainer()
            .get(batchKeyTag, PersistentDataType.STRING);
        if (null == raw) return;
        event.setCancelled(true);
    }
}
