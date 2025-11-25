package io.github.sbobicus.socialsupper.listeners;

import io.github.sbobicus.socialsupper.SocialSupperPlugin;
import io.github.sbobicus.socialsupper.assay.AssayableComponent;
import io.github.sbobicus.socialsupper.assay.AssayableComponent.Comparison;
import io.github.sbobicus.socialsupper.batch.BatchData;
import io.github.sbobicus.socialsupper.batch.BatchService;
import io.github.sbobicus.socialsupper.food.FoodData;
import io.github.sbobicus.socialsupper.food.FoodService;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;
import java.util.UUID;

public class AssayListener implements Listener {

    private final BatchService batchService;
    private final FoodService foodService;
    private final NamespacedKey batchKeyTag;
    private final NamespacedKey foodKeyTag;

    public AssayListener(SocialSupperPlugin plugin) {
        this.batchService = plugin.getBatchService();
        this.foodService = plugin.getFoodService();
        this.batchKeyTag = new NamespacedKey(plugin, "batchKey");
        this.foodKeyTag = new NamespacedKey(plugin, "foodKey");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItem(EquipmentSlot.HAND);
        ItemStack off = player.getInventory().getItem(EquipmentSlot.OFF_HAND);

        Optional<AssayableComponent> mainAssayOpt = getBatchAssayable(main);
        Optional<AssayableComponent> offAssayOpt = getBatchAssayable(off);

        if (mainAssayOpt.isEmpty() && offAssayOpt.isEmpty()) {
            mainAssayOpt = getFoodAssayable(main);
            offAssayOpt = getFoodAssayable(off);
        }

        if (mainAssayOpt.isEmpty() || offAssayOpt.isEmpty()) {
            return;
        }

        AssayableComponent M = mainAssayOpt.get();
        AssayableComponent O = offAssayOpt.get();

        if (M == O) {
            player.sendMessage("These taste identical.");
            return;
        }

        // Consume one of each
        main.setAmount(main.getAmount() - 1);
        off.setAmount(off.getAmount() - 1);

        AssayableComponent.Comparison[] cmps = {
            M.compareFlavor(O, 3), 
            M.compareSatiation(O, 3), 
            M.compareComplexity(O, 3)
        };
        String[] attrNames = {"Flavor", "Satiation", "Complexity"};

        player.sendMessage("Assay results:");
        for (int i = 0; i < 3; i++) {
            String rel = switch (cmps[i]) {
                case RIGHT_GREATER -> "Offhand > Mainhand";
                case LEFT_GREATER -> "Offhand < Mainhand";
                case APPROX_EQUAL -> "Offhand ≈ Mainhand";
            };
            player.sendMessage(attrNames[i] + ": " + rel);
        }
    }

    private Optional<AssayableComponent> getBatchAssayable(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return Optional.empty();
        String raw = meta.getPersistentDataContainer()
            .get(batchKeyTag, PersistentDataType.STRING);
        if (raw == null) return Optional.empty();
        Optional<UUID> uuid;
        try {
            uuid = Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            uuid = Optional.empty();
        }
        return uuid.flatMap(batchService::getBatch).map(BatchData::getAssayableComponent);
    }

    private Optional<AssayableComponent> getFoodAssayable(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return Optional.empty();
        String raw = meta.getPersistentDataContainer()
            .get(foodKeyTag, PersistentDataType.STRING);
        if (raw == null) return Optional.empty();
        Optional<UUID> uuid;
        try {
            uuid = Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            uuid = Optional.empty();
        }
        return uuid.flatMap(foodService::getFood).map(FoodData::getAssayableComponent);
    }
}
