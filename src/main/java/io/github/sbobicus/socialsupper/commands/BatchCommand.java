package io.github.sbobicus.socialsupper.commands;

import io.github.sbobicus.socialsupper.Settings;
import io.github.sbobicus.socialsupper.SocialSupperPlugin;
import io.github.sbobicus.socialsupper.batch.BatchData;
import io.github.sbobicus.socialsupper.batch.BatchService;
import io.github.sbobicus.socialsupper.food.FoodData;
import io.github.sbobicus.socialsupper.food.FoodService;
import io.github.sbobicus.socialsupper.util.LocationUtil;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class BatchCommand implements CommandExecutor {

    private final SocialSupperPlugin plugin;
    private final Settings settings;
    private final BatchService batchService;
    private final NamespacedKey batchKeyTag;
    private final FoodService foodService;
    private final NamespacedKey foodKeyTag;

    public BatchCommand(SocialSupperPlugin plugin) {
        this.plugin = plugin;
        this.batchService = plugin.getBatchService();
        this.batchKeyTag = new NamespacedKey(plugin, "batchKey");
        this.foodService = plugin.getFoodService();
        this.foodKeyTag = new NamespacedKey(plugin, "foodKey");
        this.settings = plugin.getSettings();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (args.length == 0) {
            p.sendMessage("Usage: /batch <start|stage|finish|inspect>");
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "start" -> handleStart(p, args);
            case "stage" -> handleStage(p);
            case "finish" -> handleFinish(p);
            case "inspect" -> handleInspect(p);
            default -> p.sendMessage("Unknown subcommand.");
        }
        return true;
    }

    private void handleStart(Player p, String[] args) {
        if (args.length < 2) {
            p.sendMessage("Usage: /batch start <recipe>");
            return;
        }
        String recipe = args[1].toLowerCase();
        UUID key = batchService.createBatch(recipe);
        BatchData batch = batchService.getBatch(key).get();

        ItemStack item = new ItemStack(Material.BREAD, 64);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("Batch (" + recipe + ") Stage 1");
        meta.getPersistentDataContainer().set(batchKeyTag, PersistentDataType.STRING, key.toString());
        meta.setLore(List.of(
                "Recipe: " + recipe,
                "Stage: 1",
                "Batch: " + key.toString().substring(0, 8)
        ));
        item.setItemMeta(meta);
        p.getInventory().addItem(item);
        p.sendMessage("Created new batch for recipe '" + recipe + "'.");
    }

    private void handleStage(Player p) {
        ItemStack hand = p.getInventory().getItem(EquipmentSlot.HAND);
        if (hand == null || hand.getType() == Material.AIR) {
            p.sendMessage("Hold a batch item in your main hand.");
            return;
        }
        Optional<UUID> keyOpt = getBatchKeyFromItem(hand);
        if (keyOpt.isEmpty()) {
            p.sendMessage("That doesn't look like a batch.");
            return;
        }
        UUID key = keyOpt.get();
        Optional<BatchData> dataOpt = batchService.getBatch(key);
        if (dataOpt.isEmpty()) {
            p.sendMessage("This batch is unknown.");
            return;
        }
        BatchData data = dataOpt.get();

        Block target = p.getTargetBlockExact(5);
        if (!LocationUtil.isStation(target, settings.stationBlocks)) {
            p.sendMessage("You must be looking at a station block to stage a batch.");
            return;
        }
        if (!batchService.canStage(data)) {
            p.sendMessage("This batch is not ready to advance yet.");
            return;
        }

        key = batchService.advanceStage(data);
        data = batchService.getBatch(key).get();

        ItemMeta meta = hand.getItemMeta();
        int newStage = data.getStage();
        meta.setDisplayName("Batch (" + data.getRecipeType() + ") Stage " + newStage);
        List<String> lore = meta.getLore();
        if (lore != null) {
            lore.set(1, "Stage: " + newStage);
            lore.set(2, "Batch: " + key.toString().substring(0, 8));
            meta.setLore(lore);
        }
        hand.setItemMeta(meta);

        p.sendMessage("Batch advanced to stage " + newStage + ".");
    }

    private void handleFinish(Player p) {
        ItemStack hand = p.getInventory().getItem(EquipmentSlot.HAND);
        if (hand == null || hand.getType() == Material.AIR) {
            p.sendMessage("Hold a batch item in your main hand.");
            return;
        }
        Optional<UUID> keyOpt = getBatchKeyFromItem(hand);
        if (keyOpt.isEmpty()) {
            p.sendMessage("That doesn't look like a batch.");
            return;
        }
        UUID key = keyOpt.get();
        Optional<BatchData> dataOpt = batchService.getBatch(key);
        if (dataOpt.isEmpty()) {
            p.sendMessage("This batch is unknown or expired.");
            return;
        }
        BatchData data = dataOpt.get();

        Block target = p.getTargetBlockExact(5);
        if (!LocationUtil.isStation(target, settings.stationBlocks)) {
            p.sendMessage("You must be looking at a station block to finish a batch.");
            return;
        }

        key = foodService.createFood(data);
        FoodData foodData = foodService.getFood(key).get();

        ItemMeta meta = hand.getItemMeta();
        meta.setDisplayName("Finished " + foodData.getFoodType());
        meta.setLore(List.of(
                "Recipe: " + foodData.getFoodType(),
                "Batch: " + key.toString().substring(0, 8)
        ));
        meta.getPersistentDataContainer().set(foodKeyTag, PersistentDataType.STRING, key.toString());

        hand.setItemMeta(meta);
        p.sendMessage("Finished batch into food item.");
    }

    private void handleInspect(Player p) {
        ItemStack hand = p.getInventory().getItem(EquipmentSlot.HAND);
        if (hand == null || hand.getType() == Material.AIR) {
            p.sendMessage("Hold a batch item in your main hand.");
            return;
        }
        ItemMeta meta = hand.getItemMeta();
        if (meta == null || !meta.getPersistentDataContainer().has(batchKeyTag, PersistentDataType.STRING)) {
            p.sendMessage("That does not appear to be a batch item.");
            return;
        }
        p.sendMessage("--- Batch Info ---");
        if (meta.getDisplayName() != null) p.sendMessage(meta.getDisplayName());
        if (meta.getLore() != null) {
            for (String line : meta.getLore()) {
                p.sendMessage(line);
            }
        }
    }

    private Optional<UUID> getBatchKeyFromItem(ItemStack item) {
        if (item == null) return Optional.empty();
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
