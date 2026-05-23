package com.tuservidor.cobbleclans.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.ClanMission;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MissionStorage {

    private static final Gson   GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE = "config/cobbleclans/missions.json";

    // missionId → mission definition
    private static final ConcurrentHashMap<UUID, ClanMission> missions = new ConcurrentHashMap<>();
    // clanId → Map<missionId, progress>
    private static final ConcurrentHashMap<UUID, Map<UUID, Integer>> progress = new ConcurrentHashMap<>();

    private MissionStorage() {}

    public static void load() {
        try {
            Path p = Path.of(FILE);
            Files.createDirectories(p.getParent());
            if (!Files.exists(p)) return;
            Type type = new TypeToken<List<ClanMission>>(){}.getType();
            List<ClanMission> list = GSON.fromJson(Files.readString(p), type);
            if (list != null) list.forEach(m -> missions.put(m.getId(), m));
            CobbleClans.LOGGER.info("[Mission] Loaded {} missions", missions.size());
        } catch (IOException e) {
            ClansLogger.critical("MISSION", "Failed to load missions", e);
        }
    }

    public static void save() {
        CobbleClans.runAsync(() -> {
            try {
                Files.writeString(Path.of(FILE), GSON.toJson(new ArrayList<>(missions.values())));
            } catch (IOException e) {
                ClansLogger.critical("MISSION", "Failed to save missions", e);
            }
        });
    }

    // ── Mission CRUD ──────────────────────────────────────────────────────────

    public static void addMission(ClanMission mission) {
        missions.put(mission.getId(), mission);
        save();
    }

    public static void removeMission(UUID id) {
        missions.remove(id);
        progress.values().forEach(m -> m.remove(id));
        save();
    }

    public static Optional<ClanMission> getMission(UUID id) {
        return Optional.ofNullable(missions.get(id));
    }

    public static List<ClanMission> getAll() { return new ArrayList<>(missions.values()); }

    public static List<ClanMission> getActive() {
        return missions.values().stream().filter(ClanMission::isActive).toList();
    }

    // ── Progress tracking ─────────────────────────────────────────────────────

    public static int getProgress(UUID clanId, UUID missionId) {
        return progress.getOrDefault(clanId, Collections.emptyMap())
                       .getOrDefault(missionId, 0);
    }

    public static void addProgress(UUID clanId, UUID missionId, int amount) {
        progress.computeIfAbsent(clanId, k -> new ConcurrentHashMap<>())
                .merge(missionId, amount, Integer::sum);
    }

    public static void resetAllProgress() {
        missions.values().forEach(m -> m.getCompletedBy().clear());
        progress.clear();
        save();
        ClansLogger.missionReset(missions.size());
    }
}
