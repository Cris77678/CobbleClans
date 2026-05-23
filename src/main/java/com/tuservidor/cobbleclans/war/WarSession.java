package com.tuservidor.cobbleclans.war;

import lombok.Data;

import java.util.*;

@Data
public class WarSession {

    private UUID     warId;
    private UUID     clanAId;
    private String   clanAName;
    private UUID     clanBId;
    private String   clanBName;
    private Arena    arena;
    private WarPhase phase;
    private long     phaseStartedAt;

    // Participants confirmed for this war (up to maxPerSide)
    private List<UUID> participantsA;
    private List<UUID> participantsB;

    // PvP scoring
    private int pvpScoreA;
    private int pvpScoreB;

    // Pokémon battle reps (3 per side, randomly selected after PvP)
    private List<UUID> pokemonRepsA;
    private List<UUID> pokemonRepsB;

    // Pokémon battle results: wins per clan
    private int pokemonWinsA;
    private int pokemonWinsB;

    // Active Pokémon battle pairs: battleId -> [repA, repB]
    private Map<UUID, UUID[]> activePokemonBattles;

    public WarSession() {
        participantsA        = new ArrayList<>();
        participantsB        = new ArrayList<>();
        pokemonRepsA         = new ArrayList<>();
        pokemonRepsB         = new ArrayList<>();
        activePokemonBattles = new HashMap<>();
    }

    public WarSession(UUID warId, UUID clanAId, String clanAName,
                      UUID clanBId, String clanBName) {
        this();
        this.warId         = warId;
        this.clanAId       = clanAId;
        this.clanAName     = clanAName;
        this.clanBId       = clanBId;
        this.clanBName     = clanBName;
        this.phase         = WarPhase.CHALLENGED;
        this.phaseStartedAt = System.currentTimeMillis();
    }

    public boolean isParticipantA(UUID uuid) { return participantsA.contains(uuid); }
    public boolean isParticipantB(UUID uuid) { return participantsB.contains(uuid); }
    public boolean isParticipant(UUID uuid)  { return isParticipantA(uuid) || isParticipantB(uuid); }

    public UUID getOpponentClanId(UUID myClanId) {
        return myClanId.equals(clanAId) ? clanBId : clanAId;
    }

    public String getOpponentClanName(UUID myClanId) {
        return myClanId.equals(clanAId) ? clanBName : clanAName;
    }

    /** Randomly selects N reps from each side for Pokémon battles. */
    public void selectPokemonReps(int count) {
        pokemonRepsA = randomSample(participantsA, count);
        pokemonRepsB = randomSample(participantsB, count);
    }

    private List<UUID> randomSample(List<UUID> from, int n) {
        List<UUID> copy = new ArrayList<>(from);
        Collections.shuffle(copy);
        return copy.subList(0, Math.min(n, copy.size()));
    }

    public void advanceTo(WarPhase next) {
        this.phase          = next;
        this.phaseStartedAt = System.currentTimeMillis();
    }

    public long phaseElapsedMs() {
        return System.currentTimeMillis() - phaseStartedAt;
    }

    /** Who won the whole war: true = ClanA, false = ClanB. Only valid in FINISHED. */
    public boolean clanAWon() {
        return pokemonWinsA > pokemonWinsB;
    }
}
