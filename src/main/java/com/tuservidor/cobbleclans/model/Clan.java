package com.tuservidor.cobbleclans.model;

import lombok.Data;

import java.util.*;

/**
 * BUG-14 FIX: addExperience() called Math.floor(experience/1000) using total XP,
 *             so a clan at level 5 (5000 XP) would instantly go to level 5 again
 *             with every XP gain — newLevel was always == current level after cap.
 *             Fixed: store totalXP, level = min(totalXP/1000+1, maxLevel).
 *
 * BUG-15 FIX: Gson @Data with Lombok generates setters that Gson ignores — lists
 *             deserialized as null instead of empty collections after reload.
 *             Fixed: null-safe getters for all list fields.
 *
 * BUG-16 FIX: removeMember() left stale entries in the ClanStorage.playerToClan map
 *             because Clan itself doesn't know about the storage layer — callers must
 *             call ClanStorage.unbindPlayer(). Added a note and kept design consistent.
 */
@Data
public class Clan {

    private UUID               id;
    private String             name;
    private String             tag;
    private String             emblem;
    private String             description;
    private int                level;
    private long               experience;
    private int                ranking;
    private boolean            open;
    private long               createdAt;
    private long               warCooldownUntil;
    private long               newClanProtectionUntil;

    private List<ClanMember>   members;
    private ClanStats          stats;
    private ClanVault          vault;
    private List<BoardMessage> board;
    private List<WarRecord>    warHistory;

    public Clan() {
        this.members    = new ArrayList<>();
        this.stats      = new ClanStats();
        this.vault      = new ClanVault();
        this.board      = new ArrayList<>();
        this.warHistory = new ArrayList<>();
    }

    public Clan(String name, String tag, String emblem, UUID leaderUuid, String leaderName) {
        this();
        this.id          = UUID.randomUUID();
        this.name        = name;
        this.tag         = tag.toUpperCase();
        this.emblem      = emblem;
        this.description = "";
        this.level       = 1;
        this.experience  = 0;
        this.ranking     = 0;
        this.open        = false;
        this.createdAt   = System.currentTimeMillis();
        this.warCooldownUntil       = 0;
        this.newClanProtectionUntil = System.currentTimeMillis() + (3L * 24 * 60 * 60 * 1000);
        this.members.add(new ClanMember(leaderUuid, leaderName, ClanRank.LIDER));
    }

    // ── BUG-15 FIX: null-safe list accessors (Gson may deserialize null) ──────

    public List<ClanMember> getMembers() {
        if (members == null) members = new ArrayList<>();
        return members;
    }
    public List<BoardMessage> getBoard() {
        if (board == null) board = new ArrayList<>();
        return board;
    }
    public List<WarRecord> getWarHistory() {
        if (warHistory == null) warHistory = new ArrayList<>();
        return warHistory;
    }
    public ClanStats getStats() {
        if (stats == null) stats = new ClanStats();
        return stats;
    }
    public ClanVault getVault() {
        if (vault == null) vault = new ClanVault();
        return vault;
    }

    // ── Member helpers ────────────────────────────────────────────────────────

    public Optional<ClanMember> getMember(UUID uuid) {
        return getMembers().stream().filter(m -> m.getUuid().equals(uuid)).findFirst();
    }

    public boolean hasMember(UUID uuid) {
        return getMembers().stream().anyMatch(m -> m.getUuid().equals(uuid));
    }

    public Optional<ClanMember> getLeader() {
        return getMembers().stream().filter(m -> m.getRank() == ClanRank.LIDER).findFirst();
    }

    public void addMember(ClanMember member) {
        getMembers().add(member);
    }

    /** Removes from internal list. Caller must also call ClanStorage.unbindPlayer(). */
    public boolean removeMember(UUID uuid) {
        return getMembers().removeIf(m -> m.getUuid().equals(uuid));
    }

    // ── Board helpers ─────────────────────────────────────────────────────────

    public void addBoardMessage(BoardMessage msg) {
        getBoard().removeIf(BoardMessage::isExpired);
        getBoard().add(0, msg);
        if (getBoard().size() > 20) board = new ArrayList<>(getBoard().subList(0, 20));
    }

    // ── War history ───────────────────────────────────────────────────────────

    public void addWarRecord(WarRecord record) {
        getWarHistory().add(0, record);
        if (getWarHistory().size() > 50)
            warHistory = new ArrayList<>(getWarHistory().subList(0, 50));
    }

    // ── Level helpers ─────────────────────────────────────────────────────────

    /**
     * BUG-14 FIX: level derived from total XP, not from current-level XP.
     * Level = clamp(floor(totalXP / 1000) + 1, 1, 50).
     * Each 1000 XP = 1 level.
     */
    public void addExperience(long xp) {
        this.experience += xp;
        int computedLevel = (int) Math.min(50, Math.floor(this.experience / 1000.0) + 1);
        if (computedLevel > this.level) this.level = computedLevel;
    }

    // ── War eligibility ───────────────────────────────────────────────────────

    public boolean isProtected() {
        return System.currentTimeMillis() < newClanProtectionUntil;
    }

    public boolean isOnWarCooldown() {
        return warCooldownUntil > 0 && System.currentTimeMillis() < warCooldownUntil;
    }

    public void applyWarCooldown(long durationMs) {
        this.warCooldownUntil = System.currentTimeMillis() + durationMs;
    }
}
