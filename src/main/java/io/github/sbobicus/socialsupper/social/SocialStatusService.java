package io.github.sbobicus.socialsupper.social;

import io.github.sbobicus.socialsupper.Settings;

import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SocialStatusService {

    private final Map<UUID, SocialProfile> profiles = new ConcurrentHashMap<>();
    private final Settings settings;

    public SocialStatusService(Settings settings) {
        this.settings = settings;
    }

    // --- Profile access ---

    public SocialProfile getOrCreate(UUID uuid) {
        long now = System.currentTimeMillis();
        return profiles.computeIfAbsent(uuid, id -> new SocialProfile(id, now));
    }

    public Optional<SocialProfile> get(UUID uuid) {
        return Optional.ofNullable(profiles.get(uuid));
    }

    public Collection<SocialProfile> getAllProfiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }

    // --- Time helpers ---

    private static double millisToHours(long dt) {
        return dt / 3_600_000.0;
    }

    private static double millisToDays(long dt) {
        return dt / 86_400_000.0;
    }

    public void update(SocialProfile profile, long now) {
        long dt = now - profile.getLastUpdate();
        if (dt <= 0) return;
        applyScoreFromSustainedPower(profile, dt);
        applyInactivityDecay(profile, dt);
        applyPowerDecay(profile, dt);
        profile.setLastUpdate(now);
    }

    // --- Inactivity decay on score ---

    private void applyInactivityDecay(SocialProfile profile, long dt) {
        double daysInactive = millisToDays(dt);

        if (daysInactive <= settings.inactivityGrace) return;

        double extraDays = daysInactive - settings.inactivityGrace;
        double factor = Math.exp(-settings.scoreK * extraDays);

        double newScore = profile.getScore() * factor;
        profile.setScore(newScore);
    }

    // --- Power decay ---

    private void applyPowerDecay(SocialProfile profile, long dt) {
        double hours = millisToHours(dt);

        double oldP = profile.getPower();
        if (oldP <= 1.0) {
            return;
        }

        double newP = oldP * Math.exp(-settings.powerK * hours);
        if (newP <= 1.0) newP = 1.0;
        profile.setPower(newP);
    }

    // --- Score gain from sustained power ---

    private void applyScoreFromSustainedPower(SocialProfile profile, long dt) {
        double hours = millisToHours(dt);
        double k = settings.powerK;

        // Current power BEFORE decay
        double pStart = profile.getPower();
    
        // If P_start <= 1, we never crossed the "noticed" threshold.
        if (pStart <= 1.0) {
            return;
        }

        // Time until P(t) decays to 1.0:
        // P_start * exp(-k * t_hit) = 1 => t_hit = (1/k) * ln(P_start)
        double tHit = Math.log(pStart) / k;

        // Only integrate while P(t) >= 1, i.e. t in [0, min(H, tHit)]
        double H_eff = Math.min(hours, tHit);
        if (H_eff <= 0.0) {
            return;
        }
    
        // Integral over [0, H_eff]: ∫ log(P(t)) dt
        // = H_eff * log(P_start) - (k * H_eff^2)/2
        double integral = H_eff * Math.log(pStart) - 0.5 * k * H_eff * H_eff;

        if (integral <= 0.0) {
            return;
        }

        profile.setScore(profile.getScore() + integral);
    }

    // --- Seen hook ---

    public void onPlayerSeen(Player player) {
        long now = System.currentTimeMillis();
        SocialProfile profile = getOrCreate(player.getUniqueId());
        update(profile, now);
    }

    // --- Relative ranking ---

    public String describeRelative(Player a, Player b) {
        long now = System.currentTimeMillis();
        SocialProfile pa = getOrCreate(a.getUniqueId());
        SocialProfile pb = getOrCreate(b.getUniqueId());

        update(pa, now);
        update(pb, now);

        double effA = pa.getScore();
        double effB = pb.getScore();

        double diff = effA - effB;
        double abs = Math.abs(diff);

        String nameA = a.getName();
        String nameB = b.getName();

        if (abs < settings.socialDiffSmall) {
            return nameA + " and " + nameB + " feel like they move in the same circles.";
        } else if (abs < settings.socialDiffMedium) {
            return diff > 0
                    ? nameA + " feels slightly more influential than " + nameB + "."
                    : nameA + " feels slightly outshone by " + nameB + ".";
        } else if (abs < settings.socialDiffLarge) {
            return diff > 0
                    ? nameA + " feels clearly more influential than " + nameB + "."
                    : nameA + " feels clearly overshadowed by " + nameB + ".";
        } else {
            return diff > 0
                    ? nameA + " feels worlds above " + nameB + " in social standing."
                    : nameA + " feels dwarfed by " + nameB + "'s social presence.";
        }
    }
}
