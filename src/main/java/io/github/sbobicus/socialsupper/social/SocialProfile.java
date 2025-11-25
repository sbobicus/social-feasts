package io.github.sbobicus.socialsupper.social;

import java.util.UUID;

/**
 * Per-player social state.
 * P = social power (new money, volatile)
 * S = social score (old money, reputation)
 */
public class SocialProfile {

    private final UUID playerId;

    private double power;
    private double score;
    private long lastUpdate;

    public SocialProfile(UUID playerId, long now) {
        this.playerId = playerId;
        this.power = 0.0;
        this.score = 0.0;
        this.lastUpdate = now;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public double getPower() {
        return power;
    }

    public void setPower(double power) {
        this.power = power;
    }

    public long getLastUpdate() {
        return lastUpdate;
    }

    public void setLastUpdate(long lastUpdate) {
        this.lastUpdate = lastUpdate;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }
}

