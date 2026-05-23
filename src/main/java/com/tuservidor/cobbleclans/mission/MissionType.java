package com.tuservidor.cobbleclans.mission;

public enum MissionType {
    PVP        ("PvP",           "&c"),
    CAPTURE    ("Capturas",      "&a"),
    BOSS       ("Bosses",        "&4"),
    GATHER     ("Recolección",   "&6"),
    EXPLORE    ("Exploración",   "&b"),
    EVENT      ("Evento",        "&d"),
    WAR        ("Guerra",        "&e"),
    COMMUNITY  ("Comunitaria",   "&f");

    private final String displayName;
    private final String color;

    MissionType(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() { return displayName; }
    public String getColor()       { return color; }
    public String formatted()      { return color + displayName; }
}
