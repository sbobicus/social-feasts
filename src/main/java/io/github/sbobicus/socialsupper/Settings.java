package io.github.sbobicus.socialsupper;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.bukkit.configuration.file.FileConfiguration;

public final class Settings {

    public final List<String> stationBlocks;
    public final List<String> tastingBlocks;

    public final double rotLambda;
    public final double rotAlpha;
    public final double rotBeta;
    public final long rotMinWait;

    public final List<String> recipes;
    public final Map<String, Integer> maxStages;
    public final Map<String, Double> baseStrengths;
    public final List<Long> stageDurations;

    public final double batchLossMean;
    public final double batchLossStdDev;
    public final int assayTolerance;
    public final double qualityK;

    public final double feastJoinRadius;
    public final double minFeastDistanceSQ;
    public final long feastTimeout;

    public final double biteGainScale;
    public final double bitePrestigeFactor;
    public final double biteBaseIncrement;

    public final double inactivityGrace;
    public final double scoreK;
    public final double powerK;
    public final double scoreEqualizerK;

    public final double socialDiffSmall;
    public final double socialDiffMedium;
    public final double socialDiffLarge;

    private static record RS(String type, Integer maxStages, Double baseStrength) {}

    public Settings(FileConfiguration config) {
        this.stationBlocks = config.getStringList("stations");
        this.tastingBlocks = config.getStringList("tastingBlocks");

        Stream<RS> recipeSettings = config.getMapList("recipes").stream()
            .map(m -> new RS((String) m.get("type"), 
                             (Integer)m.get("maxStage"),
                             (Double) m.get("baseStrength")));

        this.recipes = recipeSettings
            .map(RS::type)
            .collect(Collectors.toList());

        this.maxStages = recipeSettings
            .collect(Collectors.toMap(RS::type, RS::maxStages));

        this.baseStrengths = recipeSettings
            .collect(Collectors.toMap(RS::type, RS::baseStrength));

        this.stageDurations = config
            .getLongList("stage-duration")
            .stream()
            .map(x -> 1000L * x)
            .collect(Collectors.toList());

        this.rotLambda = config.getDouble("rot.lambda", 1.0);
        this.rotAlpha = config.getDouble("rot.alpha", 0.0);
        this.rotBeta = config.getDouble("rot.beta", 0.0);
        this.rotMinWait = config.getLong("rot.minimum-wait", 10L);

        this.batchLossMean = config.getInt("batch.mean-loss", 10);
        this.batchLossStdDev = 
            config.getInt("batch.standard-deviation-loss", 4); 
        this.assayTolerance = config.getInt("batch.assay-tolerance", 3);
        this.qualityK = config.getDouble("batch.quality-convexity", 1.5);

        this.feastJoinRadius = config.getDouble("feast.join-radius", 4.0);
        this.minFeastDistanceSQ = feastJoinRadius * feastJoinRadius * 4.0;
        long timeoutSeconds = config.getLong("feast.timeout-seconds", 600L);
        this.feastTimeout = timeoutSeconds * 1000L;

        this.biteGainScale = config.getDouble("bite.gain-scale", 0.3);
        this.bitePrestigeFactor = config.getDouble("bite.prestige-factor", .1);
        this.biteBaseIncrement = config.getDouble("bite.base-increment", 10);

        this.inactivityGrace = config.getDouble("social.grace-days", 7);
        double scoreHalfLife = 
            config.getDouble("social.score-half-life-days", 60);
        this.scoreK = Math.log(2.0) / scoreHalfLife;
        double powerHalfLife = 
            config.getDouble("social.power-half-life-hours", 12.0);
        this.powerK = Math.log(2.0) / powerHalfLife;
        double scoreEqualizerHalfLife = 
            config.getDouble("social.equalizer-half-life-hours", 1.0);
        this.scoreEqualizerK = Math.log(2.0) / scoreEqualizerHalfLife;

        this.socialDiffSmall = 
            config.getDouble("social.diff-small", 50.0);
        this.socialDiffMedium = 
            config.getDouble("social.diff-medium", 150.0);
        this.socialDiffLarge = 
            config.getDouble("social.diff-large", 400.0);
    }
}
