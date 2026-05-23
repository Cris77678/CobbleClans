package com.tuservidor.cobbleclans.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.logging.ClansLogger;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ArenaManager {

    private static final Gson   GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE = "config/cobbleclans/arenas.json";

    private static final ConcurrentHashMap<UUID, Arena> arenas = new ConcurrentHashMap<>();

    private ArenaManager() {}

    public static void load() {
        try {
            Path p = Path.of(FILE);
            Files.createDirectories(p.getParent());
            if (!Files.exists(p)) return;
            Type type = new TypeToken<List<Arena>>(){}.getType();
            List<Arena> list = GSON.fromJson(Files.readString(p), type);
            if (list != null) list.forEach(a -> arenas.put(a.getId(), a));
            CobbleClans.LOGGER.info("[Arena] Loaded {} arenas", arenas.size());
        } catch (IOException e) {
            ClansLogger.critical("ARENA", "Failed to load arenas", e);
        }
    }

    public static void save() {
        CobbleClans.runAsync(() -> {
            try {
                Files.writeString(Path.of(FILE), GSON.toJson(new ArrayList<>(arenas.values())));
            } catch (IOException e) {
                ClansLogger.critical("ARENA", "Failed to save arenas", e);
            }
        });
    }

    public static void addArena(Arena arena) {
        arenas.put(arena.getId(), arena);
        save();
    }

    public static void removeArena(UUID id) {
        arenas.remove(id);
        save();
    }

    public static Optional<Arena> getArena(UUID id) {
        return Optional.ofNullable(arenas.get(id));
    }

    public static Optional<Arena> getByName(String name) {
        return arenas.values().stream()
            .filter(a -> a.getName().equalsIgnoreCase(name)).findFirst();
    }

    public static List<Arena> getAll() { return new ArrayList<>(arenas.values()); }

    public static List<Arena> getActive() {
        return arenas.values().stream().filter(Arena::isActive).toList();
    }

    /** Returns a random active, fully-configured arena. */
    public static Optional<Arena> pickRandom() {
        List<Arena> eligible = arenas.values().stream()
            .filter(a -> a.isActive() && a.isFullyConfigured()).toList();
        if (eligible.isEmpty()) return Optional.empty();
        return Optional.of(eligible.get(new Random().nextInt(eligible.size())));
    }
}
