package com.tuservidor.cobbleclans.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.Clan;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class ClanStorage {

    private static final Gson   GSON     = new GsonBuilder().setPrettyPrinting().create();
    private static final String DATA_DIR = "config/cobbleclans/clans/";

    // Main clan cache: clanId → Clan
    private static final ConcurrentHashMap<UUID, Clan> cache = new ConcurrentHashMap<>();
    // Fast lookup: playerUuid → clanId
    private static final ConcurrentHashMap<UUID, UUID> playerToClan = new ConcurrentHashMap<>();

    private ClanStorage() {}

    // ── Init ──────────────────────────────────────────────────────────────────

    public static void loadAll() {
        long start = System.currentTimeMillis();
        try {
            Path dir = Path.of(DATA_DIR);
            Files.createDirectories(dir);
            if (!Files.exists(dir)) return;
            List<Path> files = Files.list(dir)
                .filter(p -> p.toString().endsWith(".json"))
                .collect(Collectors.toList());
            for (Path p : files) {
                try {
                    Clan clan = GSON.fromJson(Files.readString(p), Clan.class);
                    if (clan != null && clan.getId() != null) {
                        cache.put(clan.getId(), clan);
                        clan.getMembers().forEach(m -> playerToClan.put(m.getUuid(), clan.getId()));
                    }
                } catch (Exception e) {
                    ClansLogger.saveCorrupted(p.toString(), e);
                }
            }
        } catch (IOException e) {
            ClansLogger.critical("STORAGE", "Failed to load clans", e);
        }
        long elapsed = System.currentTimeMillis() - start;
        if (elapsed > 200) ClansLogger.slowOperation("ClanStorage.loadAll", elapsed);
        ClansLogger.modReady(cache.size());
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public static Clan get(UUID clanId) {
        return cache.get(clanId);
    }

    public static Optional<Clan> findByName(String name) {
        return cache.values().stream()
            .filter(c -> c.getName().equalsIgnoreCase(name)).findFirst();
    }

    public static Optional<UUID> getClanIdForPlayer(UUID playerUuid) {
        return Optional.ofNullable(playerToClan.get(playerUuid));
    }

    public static Optional<Clan> getClanForPlayer(UUID playerUuid) {
        UUID clanId = playerToClan.get(playerUuid);
        if (clanId == null) return Optional.empty();
        return Optional.ofNullable(cache.get(clanId));
    }

    public static boolean playerHasClan(UUID playerUuid) {
        return playerToClan.containsKey(playerUuid);
    }

    public static void save(Clan clan) {
        cache.put(clan.getId(), clan);
        // Rebuild playerToClan for this clan
        clan.getMembers().forEach(m -> playerToClan.put(m.getUuid(), clan.getId()));
        saveAsync(clan);
    }

    public static void delete(UUID clanId) {
        Clan clan = cache.remove(clanId);
        if (clan != null) {
            clan.getMembers().forEach(m -> playerToClan.remove(m.getUuid()));
            CobbleClans.runAsync(() -> {
                try {
                    Files.deleteIfExists(clanFile(clanId));
                } catch (IOException e) {
                    ClansLogger.saveFailed(clanId, e.getMessage());
                }
            });
        }
    }

    public static List<Clan> getAllClans() {
        return new ArrayList<>(cache.values());
    }

    /** Remove player from their clan's playerToClan entry (call on kick/leave). */
    public static void unbindPlayer(UUID playerUuid) {
        playerToClan.remove(playerUuid);
    }

    /** Sorted leaderboard by ranking score. */
    public static List<Clan> getLeaderboard(int limit) {
        return cache.values().stream()
            .sorted(Comparator.comparingInt(
                c -> -c.getStats().getRankingScore(c.getLevel())))
            .limit(limit)
            .collect(Collectors.toList());
    }

    public static void triggerAutosave() {
        cache.values().forEach(ClanStorage::saveAsync);
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private static void saveAsync(Clan clan) {
        CobbleClans.runAsync(() -> {
            long start = System.currentTimeMillis();
            try {
                Path file = clanFile(clan.getId());
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(clan));
                long elapsed = System.currentTimeMillis() - start;
                if (elapsed > 100) ClansLogger.slowOperation("ClanStorage.saveAsync", elapsed);
            } catch (IOException e) {
                ClansLogger.saveFailed(clan.getId(), e.getMessage());
            }
        });
    }

    private static Path clanFile(UUID clanId) {
        return Path.of(DATA_DIR + clanId + ".json");
    }
}
