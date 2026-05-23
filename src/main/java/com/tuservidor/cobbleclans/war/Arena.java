package com.tuservidor.cobbleclans.war;

import lombok.Data;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class Arena {

    private UUID          id;
    private String        name;
    private String        world;
    private List<BlockPos> lobbySpawnsA;   // spawn points for clan A lobby
    private List<BlockPos> lobbySpawnsB;   // spawn points for clan B lobby
    private List<BlockPos> pvpSpawnsA;     // PvP phase spawn for team A
    private List<BlockPos> pvpSpawnsB;     // PvP phase spawn for team B
    private List<BlockPos> pokemonSpawnsA; // Pokémon battle positions team A
    private List<BlockPos> pokemonSpawnsB; // Pokémon battle positions team B
    private boolean        active;

    public Arena() {
        lobbySpawnsA   = new ArrayList<>();
        lobbySpawnsB   = new ArrayList<>();
        pvpSpawnsA     = new ArrayList<>();
        pvpSpawnsB     = new ArrayList<>();
        pokemonSpawnsA = new ArrayList<>();
        pokemonSpawnsB = new ArrayList<>();
    }

    public Arena(String name, String world) {
        this();
        this.id     = UUID.randomUUID();
        this.name   = name;
        this.world  = world;
        this.active = false;
    }

    public BlockPos getLobbySpawn(boolean teamA, int index) {
        List<BlockPos> list = teamA ? lobbySpawnsA : lobbySpawnsB;
        if (list.isEmpty()) return BlockPos.ORIGIN;
        return list.get(index % list.size());
    }

    public BlockPos getPvpSpawn(boolean teamA, int index) {
        List<BlockPos> list = teamA ? pvpSpawnsA : pvpSpawnsB;
        if (list.isEmpty()) return BlockPos.ORIGIN;
        return list.get(index % list.size());
    }

    public BlockPos getPokemonSpawn(boolean teamA, int index) {
        List<BlockPos> list = teamA ? pokemonSpawnsA : pokemonSpawnsB;
        if (list.isEmpty()) return BlockPos.ORIGIN;
        return list.get(index % list.size());
    }

    public boolean isFullyConfigured() {
        return !lobbySpawnsA.isEmpty() && !lobbySpawnsB.isEmpty()
            && !pvpSpawnsA.isEmpty()   && !pvpSpawnsB.isEmpty()
            && !pokemonSpawnsA.isEmpty() && !pokemonSpawnsB.isEmpty();
    }
}
