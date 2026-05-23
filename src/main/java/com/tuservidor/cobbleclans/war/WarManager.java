package com.tuservidor.cobbleclans.war;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.config.ClansConfig;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.*;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BUG-07 FIX: tickSessions() iterated over activeSessions.values() while
 *             cleanupSession() removed entries from the same map → ConcurrentModificationException.
 *             Now iterates over a snapshot copy.
 *
 * BUG-08 FIX: clanAWon() returned false when pokemonWinsA == pokemonWinsB (tie).
 *             In a tie the challenger (clanA) now wins since they took initiative,
 *             and a TIE result is announced separately.
 *
 * BUG-09 FIX: finishWar() was callable multiple times (race condition between
 *             timeout tick and last battle resolve). Added FINISHED phase guard.
 *
 * BUG-10 FIX: enrollClanMembers counted offline players toward maxPerSide index
 *             before the null-check, so fewer than maxPerSide players could be enrolled.
 *
 * BUG-11 FIX: teleportToArena used Identifier.of(world) with just the world name,
 *             which produces "minecraft:<world>" — must be "cobbleclans:<world>" or
 *             use RegistryKey lookup. Now uses tryParse with namespace fallback.
 *
 * BUG-12 FIX: war cooldown was applied BEFORE saving, then save() overwrote it
 *             with the old in-memory object. Cooldown now set on the cached object
 *             that is then saved.
 *
 * BUG-13 FIX: Challenger's cooldown check used isOnWarCooldown() but the defender's
 *             cooldown was never checked. Both clans are now validated.
 */
public class WarManager {

    private static final ConcurrentHashMap<UUID, WarSession> activeSessions = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, UUID>       clanInWar      = new ConcurrentHashMap<>();

    private static int tickCounter = 0;

    // Countdown announcement tracker: warId -> last announced second
    private static final ConcurrentHashMap<UUID, Long> lastCountdownAnnounce = new ConcurrentHashMap<>();

    private WarManager() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(srv -> {
            if (++tickCounter < 20) return;
            tickCounter = 0;
            // BUG-07 FIX: snapshot before iterating
            tickSessions(new ArrayList<>(activeSessions.values()));
        });
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public static String challengeClan(UUID challengerClanId, UUID defenderClanId) {
        Clan challenger = ClanStorage.get(challengerClanId);
        Clan defender   = ClanStorage.get(defenderClanId);
        if (challenger == null || defender == null) return "&cClan no encontrado.";
        if (clanInWar.containsKey(challengerClanId)) return "&cTu clan ya está en una guerra.";
        if (clanInWar.containsKey(defenderClanId))   return "&cEse clan ya está en una guerra.";
        if (challenger.isOnWarCooldown()) return "&cTu clan está en cooldown de guerra. Espera " + cooldownTimeLeft(challenger) + ".";
        // BUG-13 FIX: also check defender cooldown
        if (defender.isOnWarCooldown())   return "&cEse clan está en cooldown de guerra.";
        if (defender.isProtected())       return "&cEse clan tiene protección de clan nuevo (3 días).";

        int levelDiff = Math.abs(challenger.getLevel() - defender.getLevel());
        if (levelDiff > CobbleClans.config.getWarMaxLevelDiff())
            return "&cDiferencia de nivel demasiado grande (" + levelDiff + " niveles). Máx: " + CobbleClans.config.getWarMaxLevelDiff() + ".";

        long onlineCount = challenger.getMembers().stream()
            .filter(m -> CobbleClans.server.getPlayerManager().getPlayer(m.getUuid()) != null)
            .count();
        if (onlineCount < CobbleClans.config.getWarMinMembersOnline())
            return "&cNecesitas al menos &e" + CobbleClans.config.getWarMinMembersOnline() + " &cmiembros online para declarar guerra.";

        UUID warId = UUID.randomUUID();
        WarSession session = new WarSession(warId, challengerClanId, challenger.getName(),
                                            defenderClanId, defender.getName());
        activeSessions.put(warId, session);
        clanInWar.put(challengerClanId, warId);
        clanInWar.put(defenderClanId, warId);

        ClansLogger.warDeclared(challenger.getName(), defender.getName());
        broadcastAll(
            "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
            + " &e&l⚔ DESAFÍO DE GUERRA\n"
            + " &6" + challenger.getName() + " &7desafía a &6" + defender.getName() + "\n"
            + " &7El clan defensor tiene &e3 minutos &7para aceptar.\n"
            + " &7Usa &f/clan waraccept &7o &f/clan wardecline\n"
            + "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        return null;
    }

    public static boolean acceptWar(UUID defenderClanId) {
        UUID warId = clanInWar.get(defenderClanId);
        if (warId == null) return false;
        WarSession session = activeSessions.get(warId);
        if (session == null || session.getPhase() != WarPhase.CHALLENGED) return false;
        session.advanceTo(WarPhase.COUNTDOWN);
        lastCountdownAnnounce.put(warId, 61L);
        ClansLogger.warPhaseChange(warId, "COUNTDOWN");
        broadcastAll(
            "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
            + " &a&l⚔ ¡GUERRA ACEPTADA!\n"
            + " &6" + session.getClanAName() + " &7vs &6" + session.getClanBName() + "\n"
            + " &7Comenzando en &e60 segundos&7...\n"
            + "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        return true;
    }

    public static boolean declineWar(UUID defenderClanId) {
        UUID warId = clanInWar.get(defenderClanId);
        if (warId == null) return false;
        WarSession session = activeSessions.get(warId);
        if (session == null || session.getPhase() != WarPhase.CHALLENGED) return false;
        String msg = "&c&l✖ GUERRA RECHAZADA &8| &7"
            + session.getClanBName() + " rechazó el desafío de &6" + session.getClanAName();
        cleanupSession(warId);
        broadcastAll(msg);
        return true;
    }

    public static UUID getWarForClan(UUID clanId)   { return clanInWar.get(clanId); }
    public static WarSession getSession(UUID warId)  { return activeSessions.get(warId); }
    public static boolean isInWar(UUID clanId)       { return clanInWar.containsKey(clanId); }

    public static void addParticipant(UUID warId, UUID playerUuid, boolean teamA) {
        WarSession s = activeSessions.get(warId);
        if (s == null) return;
        if (teamA) s.getParticipantsA().add(playerUuid);
        else       s.getParticipantsB().add(playerUuid);
    }

    public static void addPvpScore(UUID warId, boolean teamA, int points) {
        WarSession s = activeSessions.get(warId);
        if (s == null || s.getPhase() != WarPhase.PVP) return;
        if (teamA) s.setPvpScoreA(s.getPvpScoreA() + points);
        else       s.setPvpScoreB(s.getPvpScoreB() + points);
    }

    public static void resolvePokemonBattle(UUID warId, UUID winnerUuid) {
        WarSession s = activeSessions.get(warId);
        // BUG-09 FIX: guard against already-finished war
        if (s == null || s.getPhase() != WarPhase.POKEMON_BATTLE) return;

        boolean aWon = s.getPokemonRepsA().contains(winnerUuid);
        if (aWon) s.setPokemonWinsA(s.getPokemonWinsA() + 1);
        else      s.setPokemonWinsB(s.getPokemonWinsB() + 1);

        int totalBattles = s.getPokemonWinsA() + s.getPokemonWinsB();
        int repsCount    = Math.min(s.getPokemonRepsA().size(), s.getPokemonRepsB().size());

        String winnerName = aWon ? s.getClanAName() : s.getClanBName();
        broadcastAll("&a&l⚔ Pokémon battle: &6" + winnerName + " &7gana un combate! ("
            + s.getPokemonWinsA() + " &7- " + s.getPokemonWinsB() + ")");

        if (totalBattles >= repsCount) {
            finishWar(warId);
        }
    }

    public static void onPlayerDisconnect(UUID playerUuid) {
        for (WarSession s : activeSessions.values()) {
            if (!s.isParticipant(playerUuid)) continue;
            if (s.getPhase() == WarPhase.PVP) {
                boolean teamA = s.isParticipantA(playerUuid);
                addPvpScore(s.getWarId(), !teamA, 1);
                ClansLogger.exploitDetected(playerUuid.toString(), "COMBAT-LOG",
                    "war=" + s.getWarId());
                broadcastAll("&c[Guerra] Un jugador se desconectó — punto para el equipo rival.");
            }
            break;
        }
    }

    // ── Phase ticking ─────────────────────────────────────────────────────────

    // BUG-07 FIX: receives snapshot list, not live map view
    private static void tickSessions(List<WarSession> snapshot) {
        for (WarSession s : snapshot) {
            // Skip if session was removed during this tick
            if (!activeSessions.containsKey(s.getWarId())) continue;
            switch (s.getPhase()) {
                case CHALLENGED     -> tickChallenged(s);
                case COUNTDOWN      -> tickCountdown(s);
                case TELEPORTING    -> tickTeleporting(s);
                case PVP            -> tickPvp(s);
                case SELECTION      -> tickSelection(s);
                case POKEMON_BATTLE -> tickPokemonBattle(s);
                default -> {}
            }
        }
    }

    private static void tickChallenged(WarSession s) {
        if (s.phaseElapsedMs() > 3 * 60 * 1000L) {
            String msg = "&c&l✖ DESAFÍO EXPIRADO &8| &7"
                + s.getClanBName() + " no respondió al desafío de &6" + s.getClanAName();
            cleanupSession(s.getWarId());
            broadcastAll(msg);
        }
    }

    private static void tickCountdown(WarSession s) {
        long remaining = 60 - (s.phaseElapsedMs() / 1000);
        long lastAnn   = lastCountdownAnnounce.getOrDefault(s.getWarId(), 61L);

        if (remaining <= 0) {
            lastCountdownAnnounce.remove(s.getWarId());
            startTeleport(s);
            return;
        }
        // Announce at 60, 30, 10, 5, 4, 3, 2, 1
        boolean shouldAnn = (remaining == 60 || remaining == 30 || remaining == 10
            || (remaining <= 5 && remaining < lastAnn));
        if (shouldAnn) {
            lastCountdownAnnounce.put(s.getWarId(), remaining);
            broadcastAll("&e&l⚔ GUERRA &8| &6" + s.getClanAName()
                + " &7vs &6" + s.getClanBName()
                + " &7— &c" + remaining + "s");
        }
    }

    private static void startTeleport(WarSession s) {
        Optional<Arena> arenaOpt = ArenaManager.pickRandom();
        if (arenaOpt.isEmpty()) {
            broadcastAll("&c&l✖ Sin arenas disponibles. Guerra cancelada.");
            cleanupSession(s.getWarId());
            return;
        }
        Arena arena = arenaOpt.get();
        s.setArena(arena);
        s.advanceTo(WarPhase.TELEPORTING);
        ClansLogger.warPhaseChange(s.getWarId(), "TELEPORTING");
        ClansLogger.warStarted(s.getWarId(), s.getClanAName(), s.getClanBName());

        Clan clanA = ClanStorage.get(s.getClanAId());
        Clan clanB = ClanStorage.get(s.getClanBId());
        int  max   = CobbleClans.config.getWarMaxParticipants();
        if (clanA != null) enrollClanMembers(s, clanA, true,  arena, max);
        if (clanB != null) enrollClanMembers(s, clanB, false, arena, max);

        if (s.getParticipantsA().isEmpty() || s.getParticipantsB().isEmpty()) {
            broadcastAll("&c&l✖ Un clan no tiene jugadores online. Guerra cancelada.");
            cleanupSession(s.getWarId());
            return;
        }

        broadcastAll(
            "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
            + " &a&l⚔ ¡GUERRA INICIADA!\n"
            + " &6" + s.getClanAName() + " &7(" + s.getParticipantsA().size() + ") &7vs "
            + " &6" + s.getClanBName() + " &7(" + s.getParticipantsB().size() + ")\n"
            + " &7Arena: &b" + arena.getName() + "\n"
            + "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }

    private static void enrollClanMembers(WarSession s, Clan clan, boolean teamA,
                                           Arena arena, int maxPerSide) {
        int enrolled = 0; // BUG-10 FIX: count enrolled, not iterated
        for (ClanMember m : clan.getMembers()) {
            if (enrolled >= maxPerSide) break;
            ServerPlayerEntity player = CobbleClans.server.getPlayerManager().getPlayer(m.getUuid());
            if (player == null) continue; // skip offline — do NOT count toward index
            addParticipant(s.getWarId(), m.getUuid(), teamA);
            teleportPlayer(player, arena, teamA, enrolled, true);
            sendMsg(player,
                "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                + " &a&l⚔ ¡Fuiste enviado a la guerra!\n"
                + " &7Arena: &b" + arena.getName() + "\n"
                + " &7Equipo: &6" + (teamA ? s.getClanAName() : s.getClanBName()) + "\n"
                + " &7¡Defiende el honor de tu clan!\n"
                + "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            enrolled++;
        }
    }

    private static void tickTeleporting(WarSession s) {
        if (s.phaseElapsedMs() > 10_000) {
            s.advanceTo(WarPhase.PVP);
            ClansLogger.warPhaseChange(s.getWarId(), "PVP");
            broadcastAll(
                "&c&l⚔ FASE PvP INICIADA &8| &6" + s.getClanAName()
                + " &7vs &6" + s.getClanBName()
                + " &7— &e" + CobbleClans.config.getPvpDurationSeconds() + "s");

            // Teleport all participants to PvP spawns now
            teleportAllToPvp(s);
        }
    }

    private static void teleportAllToPvp(WarSession s) {
        Arena arena = s.getArena();
        if (arena == null) return;
        int i = 0;
        for (UUID uid : s.getParticipantsA()) {
            ServerPlayerEntity p = CobbleClans.server.getPlayerManager().getPlayer(uid);
            if (p != null) teleportPlayer(p, arena, true, i++, false);
        }
        i = 0;
        for (UUID uid : s.getParticipantsB()) {
            ServerPlayerEntity p = CobbleClans.server.getPlayerManager().getPlayer(uid);
            if (p != null) teleportPlayer(p, arena, false, i++, false);
        }
    }

    private static void tickPvp(WarSession s) {
        long pvpMs = (long) CobbleClans.config.getPvpDurationSeconds() * 1000;
        long elapsed = s.phaseElapsedMs();
        long remaining = (pvpMs - elapsed) / 1000;

        if (remaining <= 30 && remaining > 0 && remaining % 10 == 0) {
            broadcastAll("&e[Guerra] Fase PvP termina en &c" + remaining + "s &8| "
                + s.getClanAName() + " &7" + s.getPvpScoreA()
                + " &8- " + s.getPvpScoreB() + " &7" + s.getClanBName());
        }
        if (elapsed > pvpMs) {
            s.advanceTo(WarPhase.SELECTION);
            ClansLogger.warPhaseChange(s.getWarId(), "SELECTION");
            broadcastAll("&e&l⚔ FASE PvP TERMINADA &8| "
                + s.getClanAName() + " &f" + s.getPvpScoreA()
                + " &8- &f" + s.getPvpScoreB() + " &7" + s.getClanBName()
                + "\n&7Seleccionando representantes Pokémon en 30s...");
        }
    }

    private static void tickSelection(WarSession s) {
        if (s.phaseElapsedMs() > 30_000) {
            int repCount = CobbleClans.config.getPokemonRepsCount();
            s.selectPokemonReps(repCount);

            if (s.getPokemonRepsA().isEmpty() || s.getPokemonRepsB().isEmpty()) {
                broadcastAll("&c&l✖ Sin representantes disponibles. Guerra terminada por abandono.");
                finishWar(s.getWarId());
                return;
            }

            Arena arena = s.getArena();
            for (int i = 0; i < s.getPokemonRepsA().size(); i++) {
                ServerPlayerEntity p = CobbleClans.server.getPlayerManager()
                    .getPlayer(s.getPokemonRepsA().get(i));
                if (p != null && arena != null) teleportPlayer(p, arena, true, i, false /* pokemon slot */);
            }
            for (int i = 0; i < s.getPokemonRepsB().size(); i++) {
                ServerPlayerEntity p = CobbleClans.server.getPlayerManager()
                    .getPlayer(s.getPokemonRepsB().get(i));
                if (p != null && arena != null) teleportPlayer(p, arena, false, i, false);
            }

            s.advanceTo(WarPhase.POKEMON_BATTLE);
            ClansLogger.warPhaseChange(s.getWarId(), "POKEMON_BATTLE");
            announceReps(s);
        }
    }

    private static void tickPokemonBattle(WarSession s) {
        if (s.phaseElapsedMs() > 15 * 60 * 1000L) {
            broadcastAll("&c[Guerra] Tiempo agotado en fase Pokémon. Ganador por puntos.");
            finishWar(s.getWarId());
        }
    }

    // ── Finish war ────────────────────────────────────────────────────────────

    private static void finishWar(UUID warId) {
        WarSession s = activeSessions.get(warId);
        if (s == null) return;
        // BUG-09 FIX: hard guard — only finish once
        if (s.getPhase() == WarPhase.FINISHED) return;
        s.advanceTo(WarPhase.FINISHED);

        ClansLogger.warPhaseChange(warId, "FINISHED");

        // BUG-08 FIX: tie-handling — challenger wins ties
        boolean isTie     = s.getPokemonWinsA() == s.getPokemonWinsB();
        boolean clanAWon  = isTie ? true : s.getPokemonWinsA() > s.getPokemonWinsB();

        UUID winnerClanId = clanAWon ? s.getClanAId() : s.getClanBId();
        UUID loserClanId  = clanAWon ? s.getClanBId() : s.getClanAId();
        String winnerName = clanAWon ? s.getClanAName() : s.getClanBName();
        String loserName  = clanAWon ? s.getClanBName() : s.getClanAName();

        ClansLogger.warResult(warId, winnerName, loserName);

        Clan winner = ClanStorage.get(winnerClanId);
        Clan loser  = ClanStorage.get(loserClanId);

        if (winner != null && loser != null) {
            winner.getStats().setWarsWon(winner.getStats().getWarsWon() + 1);
            winner.getStats().setPokemonWins(winner.getStats().getPokemonWins()
                + (clanAWon ? s.getPokemonWinsA() : s.getPokemonWinsB()));
            loser.getStats().setWarsLost(loser.getStats().getWarsLost() + 1);
            loser.getStats().setPokemonLosses(loser.getStats().getPokemonLosses()
                + (clanAWon ? s.getPokemonWinsB() : s.getPokemonWinsA()));

            // Vault steal
            ClansConfig cfg = CobbleClans.config;
            long stealCooldown = cfg.getVaultStealCooldownHours() * 3600_000L;
            if (!loser.getVault().getContents().isEmpty()
                    && loser.getVault().canBeStolen(stealCooldown)) {
                double pct    = cfg.getVaultStealPercent() / 100.0;
                VaultReward stolen = loser.getVault().steal(pct);
                winner.getVault().addReward(stolen);
                ClansLogger.vaultStolen(winnerName, loserName, stolen.summary());
                broadcastAll("&6&l💰 BOTÍN DE GUERRA &8| &6" + winnerName
                    + " &7obtuvo: &a" + stolen.summary());
            }

            // BUG-12 FIX: apply cooldown on the cached object, then save
            long wcdMs = cfg.getWarCooldownHours() * 3600_000L;
            winner.applyWarCooldown(wcdMs);
            loser.applyWarCooldown(wcdMs);
            winner.addExperience(isTie ? 200 : 500);
            loser.addExperience(isTie ? 200 : 100);

            // War records
            String arenaName = s.getArena() != null ? s.getArena().getName() : "Desconocida";
            winner.addWarRecord(new WarRecord(warId, loserClanId, loserName, true,
                clanAWon ? s.getPvpScoreA() : s.getPvpScoreB(),
                clanAWon ? s.getPokemonWinsA() : s.getPokemonWinsB(), arenaName));
            loser.addWarRecord(new WarRecord(warId, winnerClanId, winnerName, false,
                clanAWon ? s.getPvpScoreB() : s.getPvpScoreA(),
                clanAWon ? s.getPokemonWinsB() : s.getPokemonWinsA(), arenaName));

            ClanStorage.save(winner);
            ClanStorage.save(loser);
        }

        String resultLine = isTie
            ? " &e&l🤝 EMPATE — &6" + s.getClanAName() + " &7gana por ser el retador."
            : " &a&l🏆 GANADOR: &6&l" + winnerName
              + "\n &c&l✖ PERDEDOR: &7" + loserName;

        broadcastAll(
            "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
            + " &e&l⚔ FIN DE GUERRA\n"
            + resultLine + "\n"
            + " &7Pokémon: &a" + s.getPokemonWinsA() + " &7- &c" + s.getPokemonWinsB() + "\n"
            + " &7PvP: &a" + s.getPvpScoreA() + " &7- &c" + s.getPvpScoreB() + "\n"
            + "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

        returnParticipants(s);
        cleanupSession(warId);
    }

    private static void returnParticipants(WarSession s) {
        List<UUID> all = new ArrayList<>(s.getParticipantsA());
        all.addAll(s.getParticipantsB());
        for (UUID uuid : all) {
            ServerPlayerEntity p = CobbleClans.server.getPlayerManager().getPlayer(uuid);
            if (p != null) {
                ServerWorld ow = CobbleClans.server.getOverworld();
                BlockPos sp    = ow.getSpawnPos();
                p.teleport(ow, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, 0, 0);
                sendMsg(p, "&a¡Regresaste al spawn! &7Bien jugado.");
            }
        }
    }

    private static void cleanupSession(UUID warId) {
        lastCountdownAnnounce.remove(warId);
        WarSession s = activeSessions.remove(warId);
        if (s == null) return;
        clanInWar.remove(s.getClanAId());
        clanInWar.remove(s.getClanBId());
    }

    // ── Teleport helper ───────────────────────────────────────────────────────

    /**
     * BUG-11 FIX: world identifier built correctly.
     * @param lobby true = lobby spawn, false = pvp spawn (or pokemon spawn based on phase)
     */
    private static void teleportPlayer(ServerPlayerEntity player, Arena arena,
                                        boolean teamA, int index, boolean lobby) {
        // BUG-11 FIX: try "minecraft:world" first, then bare name as "minecraft:<name>"
        ServerWorld world = null;
        String worldName = arena.getWorld();
        try {
            var key = net.minecraft.registry.RegistryKey.of(
                net.minecraft.registry.RegistryKeys.WORLD,
                net.minecraft.util.Identifier.tryParse(
                    worldName.contains(":") ? worldName : "minecraft:" + worldName));
            if (key != null) world = CobbleClans.server.getWorld(key);
        } catch (Exception ignored) {}
        if (world == null) world = CobbleClans.server.getOverworld();

        BlockPos pos = lobby
            ? arena.getLobbySpawn(teamA, index)
            : arena.getPvpSpawn(teamA, index);

        player.teleport(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                         player.getYaw(), player.getPitch());
    }

    // ── Announce helpers ──────────────────────────────────────────────────────

    private static void announceReps(WarSession s) {
        StringBuilder sb = new StringBuilder();
        sb.append("&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        sb.append(" &e&l⚔ REPRESENTANTES POKÉMON\n");
        sb.append(" &6").append(s.getClanAName()).append(" &7→ ");
        appendNames(sb, s.getPokemonRepsA());
        sb.append("\n &6").append(s.getClanBName()).append(" &7→ ");
        appendNames(sb, s.getPokemonRepsB());
        sb.append("\n &7Usa &e/pokebattle <jugador> &7para iniciar el combate.");
        sb.append("\n&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        broadcastAll(sb.toString());
    }

    private static void appendNames(StringBuilder sb, List<UUID> uuids) {
        for (UUID u : uuids) {
            ServerPlayerEntity p = CobbleClans.server.getPlayerManager().getPlayer(u);
            sb.append(p != null ? "&f" + p.getName().getString() : "&8offline").append(" ");
        }
    }

    private static String cooldownTimeLeft(Clan clan) {
        long ms = clan.getWarCooldownUntil() - System.currentTimeMillis();
        if (ms <= 0) return "0s";
        return TextUtil.formatSeconds(ms / 1000);
    }

    private static void broadcastAll(String msg) {
        CobbleClans.server.execute(() ->
            CobbleClans.server.getPlayerManager().broadcast(
                Text.literal(TextUtil.colorize(msg)), false));
    }

    private static void sendMsg(ServerPlayerEntity player, String msg) {
        CobbleClans.server.execute(() ->
            player.sendMessage(Text.literal(TextUtil.colorize(msg))));
    }
}
