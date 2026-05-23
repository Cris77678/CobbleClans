package com.tuservidor.cobbleclans.config;

import com.google.gson.GsonBuilder;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import lombok.Getter;
import lombok.Setter;

import java.io.IOException;
import java.nio.file.*;

@Getter
@Setter
public class ClansConfig {

    // ── Clan ──────────────────────────────────────────────────────────────────
    private int    maxClanMembers      = 30;
    private int    maxClanLevel        = 50;
    private int    minNameLength       = 3;
    private int    maxNameLength       = 24;
    private int    minTagLength        = 2;
    private int    maxTagLength        = 6;

    // ── War ───────────────────────────────────────────────────────────────────
    private int    warCooldownHours        = 24;
    private int    warMaxLevelDiff         = 20;
    private int    warMinMembersOnline     = 3;
    private int    warMaxParticipants      = 10;
    private int    pvpDurationSeconds      = 300;
    private int    pokemonRepsCount        = 3;

    // ── Vault ─────────────────────────────────────────────────────────────────
    private int    vaultStealPercent       = 25;
    private int    vaultStealCooldownHours = 48;

    // ── Missions ──────────────────────────────────────────────────────────────
    private long   boardMessageTtlDays = 7;
    private int    boardMaxMessages    = 20;

    // ── Season ────────────────────────────────────────────────────────────────
    private int    seasonNumber           = 1;
    private String seasonName             = "Temporada 1";
    private long   seasonEndTimestamp     = 0; // 0 = no auto-end

    // ── Prefix ────────────────────────────────────────────────────────────────
    private String prefix = "&7[&6CobbleClans&7] ";

    // ── Init ──────────────────────────────────────────────────────────────────

    public void init() {
        Path path = Path.of(CobbleClans.CONFIG_PATH);
        var gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            Files.createDirectories(path.getParent());
            if (Files.exists(path)) {
                String raw = Files.readString(path);
                ClansConfig loaded = gson.fromJson(raw, ClansConfig.class);
                if (loaded != null) {
                    CobbleClans.config = loaded;
                    ClansLogger.configLoaded(path.toString());
                } else {
                    ClansLogger.configError(path.toString(),
                        new IllegalStateException("Gson returned null"));
                }
            }
            Files.writeString(path, gson.toJson(CobbleClans.config));
        } catch (IOException e) {
            ClansLogger.configError(path.toString(), e);
        }
    }

    public void reload() { init(); ClansLogger.configReloaded(); }

    public void save() {
        Path path = Path.of(CobbleClans.CONFIG_PATH);
        var gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            Files.writeString(path, gson.toJson(this));
        } catch (IOException e) {
            ClansLogger.configError(path.toString(), e);
        }
    }
}
