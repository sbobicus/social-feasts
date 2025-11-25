package io.github.sbobicus.socialsupper.listeners;

import io.github.sbobicus.socialsupper.Settings;
import io.github.sbobicus.socialsupper.SocialSupperPlugin;
import io.github.sbobicus.socialsupper.feast.FeastManager;
import io.github.sbobicus.socialsupper.feast.FeastSession;
import io.github.sbobicus.socialsupper.food.FoodData;
import io.github.sbobicus.socialsupper.food.FoodService;
import io.github.sbobicus.socialsupper.social.SocialProfile;
import io.github.sbobicus.socialsupper.social.SocialStatusService;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class FoodConsumeListener implements Listener {

    private final JavaPlugin plugin;
    private final Settings settings;
    private final NamespacedKey foodKeyTag;
    private final FeastManager feastManager;
    private final FoodService foodService;
    private final SocialStatusService socialStatusService;

    private final Set<UUID> suppressNextFoodChange = new HashSet<>();
    private final Map<UUID, Integer> prevFood = new HashMap<>();
    private final Map<UUID, Float> prevSat = new HashMap<>();

    public FoodConsumeListener(SocialSupperPlugin plugin) {
        this.plugin = plugin;
        this.settings = plugin.getSettings();
        this.foodService = plugin.getFoodService();
        this.feastManager = plugin.getFeastManager();
        this.socialStatusService = plugin.getSocialStatusService();
        this.foodKeyTag = new NamespacedKey(plugin, "foodKey");
    }

    @EventHandler
    public void onFoodConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (null == item) return;
        Optional<FoodData> foodOpt = toFood(item);
        if (foodOpt.isEmpty()) return;

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        prevFood.put(uuid, player.getFoodLevel());
        prevSat.put(uuid, player.getSaturation());
        suppressNextFoodChange.add(uuid);

        FoodData food = foodOpt.get();
        bite(event.getPlayer(), food);
    }

    @EventHandler(ignoreCancelled = true)
    public void onRightClickFood(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return; // main hand only

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        // Only intercept when they are already full
        if (player.getFoodLevel() < 20) return;

        ItemStack item = event.getItem();
        if (item == null) return;

        Optional<FoodData> foodOpt = toFood(item);
        if (foodOpt.isEmpty()) return;

        FoodData food = foodOpt.get();

        // Cancel vanilla handling so the client doesn't get confused
        event.setCancelled(true);

        ItemStack hand = player.getInventory().getItemInMainHand();

        if (hand.getAmount() > 1) {
            hand.setAmount(hand.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        bite(player, food);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        UUID id = player.getUniqueId();
        if (!suppressNextFoodChange.remove(id)) return;

        Integer oldFood = prevFood.remove(id);
        Float oldSat = prevSat.remove(id);

        event.setFoodLevel(oldFood); // stop hunger from changing

        // Saturation isn't in the event; restore it on the next tick
        Bukkit.getScheduler().runTask(plugin, () ->
            player.setSaturation(oldSat));
    }

    private Optional<FoodData> toFood(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (null == meta) return Optional.empty();
        String raw = meta.getPersistentDataContainer()
            .get(foodKeyTag, PersistentDataType.STRING);
        if (null == raw) return Optional.empty();
        Optional<UUID> uuid;
        try {
            uuid = Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            uuid = Optional.empty();
        }
        return uuid.flatMap(foodService::getFood);
    }

    private void bite(Player player, FoodData food) {
        double strength = foodService.getFoodStrength(food);
        long now = System.currentTimeMillis();

        UUID id = player.getUniqueId();
        SocialProfile profile = socialStatusService.getOrCreate(id);
        socialStatusService.update(profile, now);
        double p = profile.getPower();
        profile.setPower(p + settings.biteBaseIncrement * strength);

        List<FeastSession> sessions = feastManager.getFeastsForDiner(player);
        if (sessions == null) return;
        for (FeastSession session : sessions) {
            session.onBite(player, strength, now);
        }
    }
}
