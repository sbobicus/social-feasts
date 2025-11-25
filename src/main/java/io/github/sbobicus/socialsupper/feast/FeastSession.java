package io.github.sbobicus.socialsupper.feast;

import org.bukkit.Bukkit;

import io.github.sbobicus.socialsupper.Settings;
import io.github.sbobicus.socialsupper.event.FeastJoinEvent;
import io.github.sbobicus.socialsupper.event.FeastSitEvent;
import io.github.sbobicus.socialsupper.event.FeastStandEvent;
import io.github.sbobicus.socialsupper.event.FeastLeaveEvent;
import io.github.sbobicus.socialsupper.event.FeastEndEvent;
import io.github.sbobicus.socialsupper.social.SocialProfile;
import io.github.sbobicus.socialsupper.social.SocialStatusService;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Stream;

/**
 * Represents a single active feast at a table.
 *
 * - Tracks diners, feast power F, and per-diner contributions.
 * - Diners must eat at least once per settings.feastTimeout or they "leave":
 *   * Their S for that stint is settled.
 *   * Their contribution to F is removed.
 * - Each bite:
 *   * Gives the eater a power gain based on current F and food strength.
 *   * Will increase feast power F.
 * - Social score S is adjusted when a diner leaves/endFeast,
 *   based on their exposure to the table's average score.
 */
public class FeastSession {

    private final UUID feastId;
    private final UUID hostId;
    private final SocialStatusService socialStatusService;
    private final FeastManager feastManager;
    private final Settings settings;
    private long lastUpdate;

    private double feastPower = 0.0;

    // For each diner:
    private static class DinerState {
        long lastDineTime;        // last time they ate at the table
        double feastContribution; // contribution to feastPower
        boolean present;          // if they're physically there

        DinerState(long now) {
            this.lastDineTime = now;
            this.feastContribution = 0.0;
            this.present = true;
        }
    }

    // Active diners currently at the table
    private final Map<UUID, DinerState> diners = new HashMap<>();

    private static class TimeoutEntry implements Comparable<TimeoutEntry> {
        final long leaveAt;
        final UUID playerId;

        TimeoutEntry(long leaveAt, UUID playerId) {
            this.leaveAt = leaveAt;
            this.playerId = playerId;
        }

        @Override
        public int compareTo(TimeoutEntry e) {
            return Long.compare(this.leaveAt, e.leaveAt);
        }
    }

    private final PriorityQueue<TimeoutEntry> timeoutQueue = new PriorityQueue<>();

    public FeastSession(UUID feastId, UUID hostId, 
                        SocialStatusService socialStatusService,
                        FeastManager feastManager,
                        Settings settings, long now) {
        this.feastId = feastId;
        this.hostId = hostId;
        this.socialStatusService = socialStatusService;
        this.feastManager = feastManager;
        this.settings = settings;
        this.lastUpdate = now;
    }

    public UUID getFeastId() {
        return feastId;
    }

    public double getFeastPower() {
        return feastPower;
    }

    public boolean isEmpty() {
        return diners.isEmpty();
    }

    private void joinFeast(Player player) {
        FeastJoinEvent event = new FeastJoinEvent(player, this);
        Bukkit.getPluginManager().callEvent(event);

        feastManager.joinFeast(this, player);

        long now = System.currentTimeMillis();
        UUID id = player.getUniqueId();
        DinerState diner = new DinerState(now);
        diners.put(id, new DinerState(now));
        long leaveAt = now + settings.feastTimeout;
        timeoutQueue.add(new TimeoutEntry(leaveAt, id));
    }

    public void onSit(Player player) {
        FeastSitEvent event = new FeastSitEvent(player, this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        UUID id = player.getUniqueId();

        long now = System.currentTimeMillis();
        updateFeast(now);
        DinerState diner = diners.get(id);
        if (null == diner) {
            joinFeast(player);
        } else {
            diner.present = true;
        }

        player.sendMessage("§eYou join the feast.");
    }

    public void onStand(Player player) {
        FeastStandEvent event = new FeastStandEvent(player, this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        long now = System.currentTimeMillis();
        updateFeast(now);

        UUID id = player.getUniqueId();
        DinerState diner = diners.get(id);

        if (diner == null) return;
        if (!diner.present) return; // already not present

        diner.present = false;

        player.sendMessage("§cYou step away from the table.");
    }

    public void onJoin(Player player) {
        long now = System.currentTimeMillis();
        updateFeast(now);
        UUID id = player.getUniqueId();
        DinerState diner = diners.get(id);
        if (null == diner) return;
        diner.present = true;
    }

    public void onQuit(Player player) {
        long now = System.currentTimeMillis();
        updateFeast(now);
        UUID id = player.getUniqueId();
        DinerState diner = diners.get(id);

        if (diner == null) return;
        if (!diner.present) return; // already not present

        diner.present = false;
    }

    /**
     * Call this when a player eats at this table.
     *
     * @param eater        the player who just took a bite
     * @param foodStrength a measure of food strength (e.g. 0-1)
     * @param now          current time
     */
    public void onBite(Player eater, double foodStrength, long now) {
        // First, timeout anyone who hasn't eaten in too long.
        updateFeast(now);

        UUID id = eater.getUniqueId();

        DinerState diner = diners.get(id);
        // Diner had aleady left
        if (null == diner || false == diner.present) { 
            return;
        }

        // Ensure this player is marked as a diner for this stint.
        long leaveAt = now + settings.feastTimeout;
        timeoutQueue.add(new TimeoutEntry(leaveAt, id));

        // Bring their social profile up to date before we inspect/modify power.
        SocialProfile profile = socialStatusService.getOrCreate(id);
        socialStatusService.update(profile, now);
        double p = profile.getPower();

        // Give the eater a slice of the current feast power based on their food strength.
        double gain = settings.biteGainScale * feastPower * foodStrength;

        profile.setPower(p + gain);

        double prestigeFactor = 1.0 + settings.bitePrestigeFactor * Math.log(p);

        double deltaF = settings.biteBaseIncrement * prestigeFactor * foodStrength;
        feastPower += deltaF;
        diner.feastContribution += deltaF;
    }

    /**
     * Periodically (or before important operations), check for diners who have not eaten
     * within settings.feastTimeout and treat them as having left the feast.
     */
    public void checkTimeouts(long target) {
        // Process all timeouts that should have fired up to target
        while (!timeoutQueue.isEmpty()) {
            TimeoutEntry entry = timeoutQueue.peek();
            if (entry.leaveAt >= target) {
                break; // next timeout is in the future
            }

            timeoutQueue.poll(); // remove it

            UUID id = entry.playerId;
            DinerState diner = diners.get(id);
            if (diner == null) {
                // Already left or not really a diner anymore.
                continue;
            }

            // Check if this entry is stale:
            long expectedLeaveAt = diner.lastDineTime + settings.feastTimeout;
            if (expectedLeaveAt != entry.leaveAt) {
                // They've eaten again since this entry was scheduled, so this timeout is stale.
                continue;
            }

            // This timeout is valid: they should have left at exactly leaveAt.
            long leaveAt = entry.leaveAt;

            // Handle leave at that precise moment.
            if (hostId == id) {
                endFeast(leaveAt);
            } else {
                handleLeave(id, leaveAt);
            }
        }
    }

    /**
     * Explicit leave (e.g. host kicks, player walks away, etc.).
     */
    public void handleLeave(Player player, long target) {
        handleLeave(player.getUniqueId(), target);
    }

    /**
     * Internal leave handler that expects exposure integrals already advanced to now.
     */
    private void handleLeave(UUID id, long target) {
        FeastLeaveEvent event = new FeastLeaveEvent(Bukkit.getPlayer(id), this);
        Bukkit.getPluginManager().callEvent(event);

        updateFeast(target);
        DinerState diner = diners.remove(id);
        if (diner == null) return;

        // Remove their contribution to feast power.
        feastPower -= diner.feastContribution;
        feastManager.leaveFeast(this, Bukkit.getPlayer(id));
    }

    /**
     * Called when the host ends the feast. Settles score for all remaining diners and clears the session.
     */
    public void endFeast(long target) {
        FeastEndEvent event = new FeastEndEvent(Bukkit.getPlayer(hostId), this);
        Bukkit.getPluginManager().callEvent(event);

        updateFeast(target);
        diners.clear();
        feastPower = 0.0;
        feastManager.endFeast(this);
    }

    public void updateFeast(long target) {
        checkTimeouts(target);
        advanceExposure(target);
    }

    /**
     * Advance time and exposure from lastUpdate to now for all
     * currently active diners, using the currentTableAvgScore.
     */
    private void advanceExposure(long target) {
        long dt = target - lastUpdate;
        if (dt <= 0)
           return;

        Stream<SocialProfile> profiles = 
            diners.keySet().stream()
                           .filter(id -> diners.get(id).present)
                           .map(id -> socialStatusService.getOrCreate(id));

        long size = profiles.count();
        if  (0 == size) {
            lastUpdate = target;
            return;
        }

        profiles.forEach(p -> socialStatusService.update(p, target));
        double sum = profiles.mapToDouble(p -> p.getScore()).sum();

        double hours = dt / 3600000.0;
        double tableAvg = sum / size;

        profiles.forEach(profile -> expose(profile, tableAvg, hours));

        lastUpdate = target;
    }

    private void expose(SocialProfile p, double tableAvg, double hours) {
        double score = p.getScore();
        double deltaS = 
            (tableAvg - score) * Math.exp(-settings.scoreEqualizerK * hours);
        p.setScore(score + deltaS);
    }
}
