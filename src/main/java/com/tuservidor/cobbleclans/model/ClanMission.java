package com.tuservidor.cobbleclans.model;

import com.tuservidor.cobbleclans.mission.MissionType;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class ClanMission {

    public enum Difficulty { EASY, MEDIUM, HARD, LEGENDARY }

    private UUID        id;
    private String      title;
    private String      description;
    private MissionType type;
    private Difficulty  difficulty;
    private int         targetValue;
    private boolean     active;

    // Per-clan progress is stored in ClanMissionProgress, not here.
    // completedBy tracks clan IDs that finished this mission.
    private List<UUID> completedBy;

    // Reward added to vault on completion
    private VaultReward vaultReward;

    // Optional: filter (e.g. "Fuego" for CAPTURE missions by type)
    private String filter;

    public ClanMission() {
        this.completedBy = new ArrayList<>();
    }

    public ClanMission(String title, String description, MissionType type,
                       Difficulty difficulty, int targetValue, VaultReward reward, String filter) {
        this();
        this.id          = UUID.randomUUID();
        this.title       = title;
        this.description = description;
        this.type        = type;
        this.difficulty  = difficulty;
        this.targetValue = targetValue;
        this.vaultReward = reward;
        this.filter      = filter;
        this.active      = true;
    }

    public boolean isCompletedBy(UUID clanId) {
        return completedBy.contains(clanId);
    }

    public void markCompletedBy(UUID clanId) {
        if (!completedBy.contains(clanId)) completedBy.add(clanId);
    }

    public String difficultyColor() {
        return switch (difficulty) {
            case EASY      -> "&a";
            case MEDIUM    -> "&e";
            case HARD      -> "&c";
            case LEGENDARY -> "&5";
        };
    }
}
