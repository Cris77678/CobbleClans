package com.tuservidor.cobbleclans.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.Clan;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class SeasonStorage {

    private static final Gson   GSON    = new GsonBuilder().setPrettyPrinting().create();
    private static final String DIR     = "config/cobbleclans/seasons/";

    private SeasonStorage() {}

    /** Saves the end-of-season snapshot. */
    public static void saveSeasonHistory(int seasonNumber, String seasonName,
                                          List<Clan> topClans) {
        CobbleClans.runAsync(() -> {
            try {
                Files.createDirectories(Path.of(DIR));
                Map<String, Object> history = new LinkedHashMap<>();
                history.put("season",     seasonNumber);
                history.put("name",       seasonName);
                history.put("endedAt",    System.currentTimeMillis());
                history.put("topClans",   buildTopClansSnapshot(topClans));
                Files.writeString(
                    Path.of(DIR + "season_" + seasonNumber + "_history.json"),
                    GSON.toJson(history));
                ClansLogger.seasonEnded(seasonName, seasonNumber);
            } catch (IOException e) {
                ClansLogger.critical("SEASON", "Failed to save season history", e);
            }
        });
    }

    private static List<Map<String, Object>> buildTopClansSnapshot(List<Clan> clans) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < Math.min(10, clans.size()); i++) {
            Clan c = clans.get(i);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("position",    i + 1);
            entry.put("name",        c.getName());
            entry.put("tag",         c.getTag());
            entry.put("level",       c.getLevel());
            entry.put("warsWon",     c.getStats().getWarsWon());
            entry.put("pokemonWins", c.getStats().getPokemonWins());
            entry.put("missions",    c.getStats().getMissionsDone());
            entry.put("score",       c.getStats().getRankingScore(c.getLevel()));
            list.add(entry);
        }
        return list;
    }
}
