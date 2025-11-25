package io.github.sbobicus.socialsupper.listeners;

import io.github.sbobicus.socialsupper.SocialSupperPlugin;
import io.github.sbobicus.socialsupper.batch.BatchData;
import io.github.sbobicus.socialsupper.batch.BatchService;
import io.github.sbobicus.socialsupper.perishable.PerishableComponent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.UUID;

public class InventoryListener implements Listener {
    private record Event(long time, PerishableComponent perishable) {}

    private final BatchService batchService;
    private final NamespacedKey batchKeyTag;

    public InventoryListener(SocialSupperPlugin plugin) {
        this.batchService = plugin.getBatchService();
        this.batchKeyTag = new NamespacedKey(plugin, "batchKey");
    }

    @EventHandler
    public void onInventory(InventoryEvent event) {
        ArrayList<UUID> batchKeys = new ArrayList<UUID>();
        Inventory inventory = event.getInventory();
        for(ItemStack item : inventory) {
            Optional<UUID> uuid = getBatchKey(item);
            if (!uuid.isEmpty())
                batchKeys.add(uuid.get());
        }
        if (batchKeys.isEmpty()) return;

        long now = System.currentTimeMillis();
        ArrayList<PerishableComponent> perishables = new ArrayList<PerishableComponent>();

        PriorityQueue<Event> pq = new PriorityQueue<Event>(Comparator.comparingLong(e -> e.time()));
        for (UUID batchKey : batchKeys) {
            Optional<BatchData> batchOption = batchService.getBatch(batchKey);
            if (batchOption.isEmpty()) {
                //TODO log something
                return;
            }
            perishables.add(batchOption.get().getPerishableComponent());
        }
        int minFreshness = Integer.MAX_VALUE;
        for (PerishableComponent perishable : perishables) {
            long rotEvent = perishable.getNextRotEvent();
             minFreshness = Math.min(minFreshness, perishable.getFreshness());
            if (rotEvent <= now)
               pq.add(new Event(rotEvent, perishable));
        }
        while (!pq.isEmpty() && pq.peek().time() <= now) {
            Event e = pq.poll();
            PerishableComponent perishable = e.perishable();
            perishable.decreaseFreshness();
            minFreshness = Math.min(minFreshness, perishable.getFreshness());
            perishable.scheduleNextRotEvent(minFreshness);
            long nextTime = perishable.getNextRotEvent();
            if (nextTime <= now) {
              pq.add(new Event(nextTime, perishable));
            }
        }
    }

    private Optional<UUID> getBatchKey(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return Optional.empty();
        String raw = meta.getPersistentDataContainer().get(batchKeyTag, PersistentDataType.STRING);
        if (raw == null) return Optional.empty();
        try {
            return Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
