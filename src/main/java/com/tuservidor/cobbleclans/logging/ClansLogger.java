package com.tuservidor.cobbleclans.logging;

import com.tuservidor.cobbleclans.CobbleClans;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public final class ClansLogger {

    private static final Logger LOG = LoggerFactory.getLogger(CobbleClans.MOD_ID);

    private ClansLogger() {}

    // ── SYSTEM ────────────────────────────────────────────────────────────────
    public static void modReady(int clansLoaded) {
        LOG.info("[SYSTEM] CobbleClans ready | Clans loaded: {}", clansLoaded);
    }
    public static void configLoaded(String path) { LOG.info("[CONFIG] Loaded from {}", path); }
    public static void configReloaded()          { LOG.info("[CONFIG] Hot-reloaded successfully"); }
    public static void configError(String path, Exception e) {
        LOG.error("[CONFIG:ERROR] Failed to parse {} - {}", path, e.getMessage());
    }

    // ── CLAN ──────────────────────────────────────────────────────────────────
    public static void clanCreated(String name, String leader) {
        LOG.info("[CLAN] Created '{}' by {}", name, leader);
    }
    public static void clanDisbanded(String name, String leader) {
        LOG.info("[CLAN] Disbanded '{}' by {}", name, leader);
    }
    public static void memberJoined(String player, String clan) {
        LOG.info("[CLAN] {} joined '{}'", player, clan);
    }
    public static void memberLeft(String player, String clan) {
        LOG.info("[CLAN] {} left '{}'", player, clan);
    }
    public static void memberKicked(String target, String by, String clan) {
        LOG.info("[CLAN] {} kicked {} from '{}'", by, target, clan);
    }
    public static void rankChanged(String target, String newRank, String by, String clan) {
        LOG.info("[CLAN] {}'s rank changed to {} by {} in '{}'", target, newRank, by, clan);
    }

    // ── WAR ───────────────────────────────────────────────────────────────────
    public static void warDeclared(String challenger, String defender) {
        LOG.info("[WAR] '{}' challenged '{}'", challenger, defender);
    }
    public static void warStarted(UUID warId, String clanA, String clanB) {
        LOG.info("[WAR:START] {} vs {} | ID: {}", clanA, clanB, warId);
    }
    public static void warPhaseChange(UUID warId, String phase) {
        LOG.info("[WAR:PHASE] {} -> {}", warId, phase);
    }
    public static void warResult(UUID warId, String winner, String loser) {
        LOG.info("[WAR:END] Winner: '{}' | Loser: '{}' | ID: {}", winner, loser, warId);
    }
    public static void vaultStolen(String attacker, String defender, String amount) {
        LOG.info("[WAR:VAULT] '{}' stole {} from '{}'", attacker, amount, defender);
    }

    // ── MISSION ───────────────────────────────────────────────────────────────
    public static void missionCompleted(String clan, String mission) {
        LOG.info("[MISSION] '{}' completed mission '{}'", clan, mission);
    }
    public static void missionReset(int count) {
        LOG.info("[MISSION] Weekly reset applied to {} missions", count);
    }

    // ── SEASON ───────────────────────────────────────────────────────────────
    public static void seasonEnded(String name, int number) {
        LOG.info("[SEASON] Season #{} '{}' ended", number, name);
    }
    public static void ceremonyStarted(String season) {
        LOG.info("[SEASON] Ceremony started for '{}'", season);
    }

    // ── STORAGE ───────────────────────────────────────────────────────────────
    public static void saveFailed(UUID uuid, String reason) {
        LOG.error("[STORAGE:FAIL] Could not save clan {} - {}", uuid, reason);
    }
    public static void saveCorrupted(String file, Exception e) {
        LOG.error("[STORAGE:CORRUPT] Failed to parse {} - {}", file, e.getMessage());
    }
    public static void slowOperation(String op, long ms) {
        LOG.warn("[PERF:SLOW] {} took {}ms", op, ms);
    }
    public static void asyncError(String task, Throwable e) {
        LOG.error("[ASYNC:ERROR] Task '{}' failed - {}", task, e.getMessage(), e);
    }

    // ── CLAN CHAT ─────────────────────────────────────────────────────────────
    public static void clanChat(String player, String clan, String message, int delivered) {
        LOG.info("[CLANCHAT] [{}] {}: {} (delivered to {} members)", clan, player, message, delivered);
    }
    public static void clanChatToggle(String player, String clan, boolean on) {
        LOG.info("[CLANCHAT] {} toggled clan chat {} in '{}'", player, on ? "ON" : "OFF", clan);
    }

    // ── EXPLOIT ───────────────────────────────────────────────────────────────
    public static void exploitDetected(String player, String type, String detail) {
        LOG.warn("[EXPLOIT] Player: {} | Type: {} | {}", player, type, detail);
    }

    // ── ADMIN ─────────────────────────────────────────────────────────────────
    public static void adminAction(String admin, String action) {
        LOG.info("[ADMIN] {} -> {}", admin, action);
    }

    // ── CRITICAL ─────────────────────────────────────────────────────────────
    public static void critical(String ctx, String msg) {
        LOG.error("[CRITICAL:{}] {}", ctx, msg);
    }
    public static void critical(String ctx, String msg, Throwable t) {
        LOG.error("[CRITICAL:{}] {}", ctx, msg, t);
    }
}
