package com.tuservidor.cobbleclans.model;

public enum ClanRank {

    LIDER    ("Líder",     "&6", 5),
    SUBLIDER ("Sub-Líder", "&e", 4),
    CAPITAN  ("Capitán",   "&a", 3),
    MIEMBRO  ("Miembro",   "&7", 2),
    RECLUTA  ("Recluta",   "&8", 1);

    private final String displayName;
    private final String color;
    private final int level;

    ClanRank(String displayName, String color, int level) {
        this.displayName = displayName;
        this.color = color;
        this.level = level;
    }

    public String getDisplayName() { return displayName; }
    public String getColor()       { return color; }
    public int    getLevel()       { return level; }

    public String formatted() {
        return color + displayName;
    }

    /** True if this rank has permission over the other (higher level = more power). */
    public boolean outranks(ClanRank other) {
        return this.level > other.level;
    }

    // ── Permission checks ──────────────────────────────────────────────────
    public boolean canInvite()        { return level >= CAPITAN.level; }
    public boolean canKick()          { return level >= SUBLIDER.level; }
    public boolean canManageRanks()   { return level >= SUBLIDER.level; }
    public boolean canDeclareWar()    { return level >= SUBLIDER.level; }
    public boolean canManageVault()   { return level >= SUBLIDER.level; }
    public boolean canEditBoard()     { return level >= CAPITAN.level; }
    public boolean canPinBoard()      { return level >= SUBLIDER.level; }
    public boolean canEditSettings()  { return level >= LIDER.level; }
    public boolean canDisband()       { return level >= LIDER.level; }
}
