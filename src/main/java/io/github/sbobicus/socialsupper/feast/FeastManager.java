package io.github.sbobicus.socialsupper.feast;

import io.github.sbobicus.socialsupper.Settings;
import io.github.sbobicus.socialsupper.social.SocialStatusService;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FeastManager {

    private final Map<FeastSession, UUID> hostsByFeast = new HashMap<>();
    private final Map<FeastSession, Location> locsByFeast = new HashMap<>();
    private final Map<UUID, List<FeastSession>> feastsByDiner = new HashMap<>();
    private final Map<FeastSession, List<UUID>> dinersByFeast = new HashMap<>();

    private final SocialStatusService statusService;
    private final Settings settings;

    public FeastManager(SocialStatusService statusService, Settings settings) {
        this.statusService = statusService;
        this.settings = settings;
    }

    // --- Feast hosting ---

    public FeastSession startFeast(Player host) {
        UUID hostId = host.getUniqueId();

        if (hostsByFeast.containsValue(hostId)) {
            host.sendMessage("§cYou are already hosting a feast.");
            return null;
        }

        // Enforce minimum distance from other feast hosts
        for (Location location : locsByFeast.values()) {
            double distanceSQ = location.distanceSquared(host.getLocation());
            if (distanceSQ <= settings.minFeastDistanceSQ) {
                host.sendMessage("§cYou are too close to another feast to start your own.");
                return null;
            }
        }

        long now = System.currentTimeMillis();
        FeastSession session = new FeastSession(
                UUID.randomUUID(),
                hostId,
                statusService,
                this,
                settings,
                now
        );

        hostsByFeast.put(session, hostId);
        locsByFeast.put(session, host.getLocation());
        host.sendMessage("§aYou begin hosting a feast.");
        return session;
    }

    public void endFeast(FeastSession session) {
        if (session == null) return;

        UUID hostId = hostsByFeast.remove(session);
        locsByFeast.remove(session);

        for (UUID id : dinersByFeast.get(session)) {
            leaveFeast(session, id);
        }

        Player host = Bukkit.getPlayer(hostId);
        host.sendMessage("§eYour feast has ended.");
    }

    public void joinFeast(FeastSession session, Player player) {
        UUID id = player.getUniqueId();
        joinFeast(session, id);
    }

    private void joinFeast(FeastSession session, UUID id) {
        List<UUID> diners = 
            dinersByFeast.getOrDefault(session, new ArrayList<UUID>());
        diners.add(id);
        dinersByFeast.put(session, diners);

        List<FeastSession> feasts = 
            feastsByDiner.getOrDefault(id, new ArrayList<FeastSession>());
        feasts.add(session);
        feastsByDiner.put(id, feasts);
    }

    public void leaveFeast(FeastSession session, Player player) {
        UUID id = player.getUniqueId();
        leaveFeast(session, id);
    }

    private void leaveFeast(FeastSession session, UUID id) {
        List<FeastSession> sessions = feastsByDiner.get(id);
        if (null == sessions) return;

        sessions.remove(session);
        if (0 == sessions.size())
            feastsByDiner.remove(id);
        else
            feastsByDiner.put(id, sessions);
    }

    public List<FeastSession> getFeastsForDiner(Player player) {
        return feastsByDiner.get(player.getUniqueId());
    }

    public void handleSit(Player player, long now) {
        hostsByFeast.keySet()
                    .stream()
                    .filter(session -> inRange(session, player))
                    .forEach(session -> session.onSit(player));
    }

    public void handleStand(Player player, long now) {
        UUID id = player.getUniqueId();
        for (FeastSession session : feastsByDiner.get(id)) {
            if (inRange(session, player)) {
                session.onStand(player);
            }
        }
    }

    public void handleQuit(Player player, long now) {
        UUID id = player.getUniqueId();
        for (FeastSession session : feastsByDiner.get(id)) {
          if (inRange(session, player)) {
            session.onQuit(player);
          }
        }
    }

    public void handleJoin(Player player, long now) {
        UUID id = player.getUniqueId();
        for (FeastSession session : feastsByDiner.get(id)) {
            if (inRange(session, player)) {
              session.onJoin(player);
              return;
            }
        }
    }

    private boolean inRange(FeastSession session, Player player) {
        Location loc = locsByFeast.get(session);
        return (loc.distanceSquared(player.getLocation()) 
                <= settings.feastJoinRadius * settings.feastJoinRadius);
    }
}

