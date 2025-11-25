package io.github.sbobicus.socialsupper;

import io.github.sbobicus.socialsupper.batch.BatchService;
import io.github.sbobicus.socialsupper.commands.BatchCommand;
import io.github.sbobicus.socialsupper.feast.FeastManager;
import io.github.sbobicus.socialsupper.food.FoodService;
import io.github.sbobicus.socialsupper.listeners.AssayListener;
import io.github.sbobicus.socialsupper.listeners.BatchConsumeListener;
import io.github.sbobicus.socialsupper.listeners.FoodConsumeListener;
import io.github.sbobicus.socialsupper.listeners.FeastConnectionListener;
import io.github.sbobicus.socialsupper.listeners.FeastSeatListener;
import io.github.sbobicus.socialsupper.listeners.InventoryListener;
import io.github.sbobicus.socialsupper.social.SocialStatusService;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.PluginManager;

public class SocialSupperPlugin extends JavaPlugin {

    private BatchService batchService;
    private FoodService foodService;
    private SocialStatusService socialStatusService;
    private FeastManager feastManager;
    private Settings settings;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        FileConfiguration cfg = getConfig();
        settings = new Settings(cfg);

        batchService = new BatchService(settings);
        foodService = new FoodService(settings);
        socialStatusService = new SocialStatusService(settings);
        feastManager = new FeastManager(socialStatusService, settings);

        getCommand("batch").setExecutor(new BatchCommand(this));
        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new AssayListener(this), this);
        pm.registerEvents(new InventoryListener(this), this);
        pm.registerEvents(new BatchConsumeListener(this), this);
        pm.registerEvents(new FoodConsumeListener(this), this);
        pm.registerEvents(new FeastSeatListener(this), this);
        pm.registerEvents(new FeastConnectionListener(this), this);

        getLogger().info("SocialSupper enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("SocialSupper disabled.");
    }

    public BatchService getBatchService() {
        return batchService;
    }

    public FoodService getFoodService() {
        return foodService;
    }

    public SocialStatusService getSocialStatusService() {
        return socialStatusService;
    }

    public FeastManager getFeastManager() {
        return feastManager;
    }

    public Settings getSettings() {
        return settings;
    }
}

