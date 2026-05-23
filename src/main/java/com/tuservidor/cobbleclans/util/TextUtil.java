package com.tuservidor.cobbleclans.util;

public final class TextUtil {

    private TextUtil() {}

    public static String colorize(String s) {
        if (s == null) return "";
        return s
            .replace("&0","\u00a70").replace("&1","\u00a71").replace("&2","\u00a72")
            .replace("&3","\u00a73").replace("&4","\u00a74").replace("&5","\u00a75")
            .replace("&6","\u00a76").replace("&7","\u00a77").replace("&8","\u00a78")
            .replace("&9","\u00a79").replace("&a","\u00a7a").replace("&b","\u00a7b")
            .replace("&c","\u00a7c").replace("&d","\u00a7d").replace("&e","\u00a7e")
            .replace("&f","\u00a7f").replace("&l","\u00a7l").replace("&r","\u00a7r")
            .replace("&n","\u00a7n").replace("&o","\u00a7o").replace("&m","\u00a7m");
    }

    public static String formatSeconds(long seconds) {
        if (seconds >= 3600) return (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m";
        if (seconds >= 60) return (seconds / 60) + "m " + (seconds % 60) + "s";
        return seconds + "s";
    }

    public static String separator(String color, int length) {
        return color + "\u2501".repeat(length);
    }

    public static String progressBar(int current, int max, int length, String fillColor, String emptyColor) {
        if (max <= 0) return emptyColor + "\u2591".repeat(length);
        int filled = Math.min((int)((current / (double) max) * length), length);
        return fillColor + "\u2588".repeat(filled) + emptyColor + "\u2591".repeat(length - filled);
    }
}
