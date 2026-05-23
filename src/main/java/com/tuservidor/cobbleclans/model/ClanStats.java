package com.tuservidor.cobbleclans.model;

import lombok.Data;

@Data
public class ClanStats {

    private int warsWon;
    private int warsLost;
    private int pokemonWins;
    private int pokemonLosses;
    private int missionsDone;
    private int defenseWins;
    private int totalContribution;

    public ClanStats() {}

    /** Ranking score formula (weighted). */
    public int getRankingScore(int clanLevel) {
        return (warsWon * 3)
             + (pokemonWins * 2)
             + (missionsDone)
             + (defenseWins * 2)
             + (clanLevel);
    }

    public void reset() {
        warsWon = 0; warsLost = 0;
        pokemonWins = 0; pokemonLosses = 0;
        missionsDone = 0; defenseWins = 0;
        totalContribution = 0;
    }
}
