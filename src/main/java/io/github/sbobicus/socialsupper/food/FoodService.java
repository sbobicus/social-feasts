package io.github.sbobicus.socialsupper.food;

import io.github.sbobicus.socialsupper.Settings;
import io.github.sbobicus.socialsupper.batch.BatchData;
import io.github.sbobicus.socialsupper.assay.AssayableComponent;
import io.github.sbobicus.socialsupper.perishable.PerishableComponent;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class FoodService {
    private final Map<UUID, FoodData> foods = new HashMap<>();
    private final Settings settings;

    public FoodService(Settings settings) {
        this.settings = settings;
    }

    public UUID createFood(BatchData batch) {
        UUID key = UUID.randomUUID();
        String foodType = batch.getRecipeType();
        AssayableComponent ac = batch.getAssayableComponent();
        PerishableComponent pc = batch.getPerishableComponent();

        FoodData data = new FoodData(foodType, ac, pc);
        foods.put(key, data);
        return key;
    }

    public Optional<FoodData> getFood(UUID key) {
        return Optional.ofNullable(foods.get(key));
    }

    public double getFoodStrength(FoodData data) {
        String foodType = data.getFoodType();
        AssayableComponent ac = data.getAssayableComponent();
        double baseStrength = settings.baseStrengths.get(foodType);
        double assayQuality = 
            (ac.getFlavor() + ac.getSatiation() + ac.getComplexity()) / 300.0;
        return baseStrength * Math.pow(assayQuality, settings.qualityK);
    }
}
