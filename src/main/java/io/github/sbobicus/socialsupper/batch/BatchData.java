package io.github.sbobicus.socialsupper.batch;

import io.github.sbobicus.socialsupper.assay.AssayableComponent;
import io.github.sbobicus.socialsupper.perishable.PerishableComponent;

import java.util.UUID;

/**
 * Batch with three hidden qualities:
 * - flavor
 * - satiation
 * - complexity
 */
public class BatchData {

    private final String recipeType;

    private int stage;
    private long lastStageStartMillis;

    private AssayableComponent assayable;
    private PerishableComponent perishable;

    public BatchData(String recipeType,
                     int stage, long lastStageStartMillis, 
                     AssayableComponent assayable,
                     PerishableComponent perishable) {
        this.recipeType = recipeType;
        this.stage = stage;
        this.lastStageStartMillis = lastStageStartMillis;
        this.assayable = assayable;
        this.perishable = perishable;
    }

    public String getRecipeType() {
        return recipeType;
    }

    public int getStage() {
        return stage;
    }

    public long getLastStageStartMillis() {
        return lastStageStartMillis;
    }

    public PerishableComponent getPerishableComponent() {
        return perishable;
    }

    public AssayableComponent getAssayableComponent() {
        return assayable;
    }
}
