package io.github.sbobicus.socialsupper.food;

import io.github.sbobicus.socialsupper.assay.AssayableComponent;
import io.github.sbobicus.socialsupper.perishable.PerishableComponent;

import java.util.UUID;

/**
 * Food with three hidden qualities:
 * - flavor
 * - satiation
 * - complexity
 */
public class FoodData {
    private final String foodType;

    private AssayableComponent assayable;
    private PerishableComponent perishable;

    public FoodData(String foodType,
                    AssayableComponent assayable,
                    PerishableComponent perishable) {
        this.foodType = foodType;
        this.assayable = assayable;
        this.perishable = perishable;
    }

    public String getFoodType() {
        return foodType;
    }

    public PerishableComponent getPerishableComponent() {
        return perishable;
    }

    public AssayableComponent getAssayableComponent() {
        return assayable;
    }
}
