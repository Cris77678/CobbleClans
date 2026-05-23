package com.tuservidor.cobbleclans.war;

public enum WarPhase {
    CHALLENGED,      // Defender has 3 min to accept
    COUNTDOWN,       // 60s global countdown before teleport
    TELEPORTING,     // Players being moved to arena
    PVP,             // Active PvP phase
    SELECTION,       // Randomly selecting 3 Pokémon reps per clan
    POKEMON_BATTLE,  // 3 Pokémon 1v1 battles
    FINISHED         // War over, rewards distributed
}
