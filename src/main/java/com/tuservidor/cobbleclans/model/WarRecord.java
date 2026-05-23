package com.tuservidor.cobbleclans.model;

import lombok.Data;

import java.util.UUID;

@Data
public class WarRecord {

    private UUID   warId;
    private UUID   opponentClanId;
    private String opponentClanName;
    private boolean won;
    private int    pvpScore;       // PvP phase points earned
    private int    pokemonWins;    // Pokémon battles won in this war
    private long   timestamp;
    private String arenaName;

    public WarRecord() {}

    public WarRecord(UUID warId, UUID opponentId, String opponentName,
                     boolean won, int pvpScore, int pokemonWins, String arenaName) {
        this.warId            = warId;
        this.opponentClanId   = opponentId;
        this.opponentClanName = opponentName;
        this.won              = won;
        this.pvpScore         = pvpScore;
        this.pokemonWins      = pokemonWins;
        this.timestamp        = System.currentTimeMillis();
        this.arenaName        = arenaName;
    }
}
