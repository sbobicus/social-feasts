package io.github.sbobicus.socialsupper.batch;

import io.github.sbobicus.socialsupper.Settings;
import io.github.sbobicus.socialsupper.assay.AssayableComponent;
import io.github.sbobicus.socialsupper.perishable.PerishableComponent;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class BatchService {
    private final Map<UUID, BatchData> batches = new HashMap<>();
    private final Settings settings;

    public BatchService(Settings settings) {
        this.settings = settings;
    }

    public UUID createBatch(String recipeType) {
        UUID key = UUID.randomUUID();
        int stage = 1;
        long now = System.currentTimeMillis();

        int flavor = 100;
        int satiation = 100;
        int complexity = 100;

        AssayableComponent ac = 
            new AssayableComponent(flavor, satiation, complexity);

        PerishableComponent pc = 
          new PerishableComponent(settings.rotLambda,
                                  settings.rotAlpha,
                                  settings.rotBeta,
                                  settings.rotMinWait,
                                  10,
                                  now);

        BatchData data = new BatchData(recipeType, stage, now, ac, pc);
        batches.put(key, data);
        return key;
    }

    public boolean canStage(BatchData data) {
        int stage = data.getStage();
        int maxStage = settings.maxStages.get(data.getRecipeType());
        if (data.getStage() >= maxStage)
            return false;
        long required = settings.stageDurations.get(stage - 1);
        long elapsed = System.currentTimeMillis() - data.getLastStageStartMillis();
        return elapsed >= required;
    }

    public UUID advanceStage(BatchData data) {
        String recipe = data.getRecipeType();

        UUID key = UUID.randomUUID();

        int stage = data.getStage() + 1;
        long now = System.currentTimeMillis();

        AssayableComponent ac = data.getAssayableComponent();
        int flavor = Math.max(0, ac.getFlavor() - sampleLoss());
        int satiation = Math.max(0, ac.getSatiation() - sampleLoss());
        int complexity = Math.max(0, ac.getComplexity() - sampleLoss());
        ac = new AssayableComponent(flavor, satiation, complexity);

        PerishableComponent pc = data.getPerishableComponent();

        BatchData nextStage = new BatchData(recipe, stage, now, ac, pc);
        batches.put(key, nextStage);
        return key;
    }

    public Optional<BatchData> getBatch(UUID key) {
        return Optional.ofNullable(batches.get(key));
    }

    private int sampleLoss() {
      ThreadLocalRandom r = ThreadLocalRandom.current();
      double u1 = r.nextDouble();
      double u2 = r.nextDouble();
      double z = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2 * Math.PI * u2); // Box-Muller
      double raw = settings.batchLossMean + settings.batchLossStdDev * z;

      int loss = (int) Math.round(Math.max(0.0, raw));
      return loss;
    }
}

