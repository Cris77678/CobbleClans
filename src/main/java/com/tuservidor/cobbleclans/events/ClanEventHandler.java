package com.tuservidor.cobbleclans.events;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.mission.MissionManager;
import com.tuservidor.cobbleclans.mission.MissionType;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.war.WarManager;
import com.tuservidor.cobbleclans.war.WarSession;
import kotlin.Unit;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.*;

public class ClanEventHandler {

    private ClanEventHandler() {}

    public static void register() {
        registerCobblemonEvents();
        registerFabricEvents();
    }

    // ── Cobblemon events ──────────────────────────────────────────────────────

    private static void registerCobblemonEvents() {

        // Pokémon captured → CAPTURE mission
        // PokemonCapturedEvent in Cobblemon 1.7.3 exposes the player directly
        CobblemonEvents.POKEMON_CAPTURED.subscribe(Priority.NORMAL, evt -> {
            try {
                // In Cobblemon 1.7.3 the event has getPlayer() on the capture context
                ServerPlayerEntity player = evt.getPlayer();
                if (player == null) return Unit.INSTANCE;

                // getTypes() returns Iterable<ElementalType> — use iterator, not .get(int)
                String typeName = "any";
                var typeIter = evt.getPokemon().getForm().getTypes().iterator();
                if (typeIter.hasNext()) {
                    typeName = typeIter.next().getName();
                }

                MissionManager.trackProgress(player.getUuid(), MissionType.CAPTURE, 1, typeName);
            } catch (Exception ignored) {}
            return Unit.INSTANCE;
        });

        // Battle victory → WAR mission + boss detection + war Pokémon phase
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.NORMAL, evt -> {
            try {
                PokemonBattle battle = evt.getBattle();
                List<BattleActor> winners = new ArrayList<>(evt.getWinners());

                // Find the winning player UUID
                UUID winnerUuid = null;
                for (BattleActor actor : winners) {
                    if (actor instanceof PlayerBattleActor pba && pba.getEntity() != null) {
                        winnerUuid = pba.getEntity().getUuid();
                        break;
                    }
                }
                if (winnerUuid == null) return Unit.INSTANCE;

                // Detect if all losers are wild (boss/wild defeat)
                boolean allLoserWild = evt.getLosers().stream()
                    .noneMatch(a -> a instanceof PlayerBattleActor);

                if (allLoserWild) {
                    MissionManager.trackProgress(winnerUuid, MissionType.BOSS, 1, null);
                } else {
                    MissionManager.trackProgress(winnerUuid, MissionType.WAR, 1, null);
                }

                // Check if this battle belongs to an active war Pokémon phase
                UUID warId = findWarForBattle(battle, winnerUuid);
                if (warId != null) {
                    final UUID fw = winnerUuid;
                    CobbleClans.server.execute(() ->
                        WarManager.resolvePokemonBattle(warId, fw));
                }
            } catch (Exception ignored) {}
            return Unit.INSTANCE;
        });
    }

    /**
     * Find if the battle belongs to a war session by checking if the winner
     * is listed as a Pokémon representative in any active war.
     */
    private static UUID findWarForBattle(PokemonBattle battle, UUID winnerUuid) {
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(winnerUuid);
        if (clanOpt.isEmpty()) return null;

        UUID warId = WarManager.getWarForClan(clanOpt.get().getId());
        if (warId == null) return null;

        WarSession session = WarManager.getSession(warId);
        if (session == null) return null;

        if (session.getPokemonRepsA().contains(winnerUuid)
                || session.getPokemonRepsB().contains(winnerUuid)) {
            return warId;
        }
        return null;
    }

    // ── Fabric events ─────────────────────────────────────────────────────────

    private static void registerFabricEvents() {

        // Player death → PvP kill tracking
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayerEntity victim)) return;
            DamageSource dmg = source;
            if (dmg.getAttacker() instanceof ServerPlayerEntity killer) {
                handlePvpKill(killer, victim);
            }
        });
    }

    private static void handlePvpKill(ServerPlayerEntity killer, ServerPlayerEntity victim) {
        // PvP mission tracking for killer
        MissionManager.trackProgress(killer.getUuid(), MissionType.PVP, 1, null);

        // War PvP score
        Optional<Clan> killerClan = ClanStorage.getClanForPlayer(killer.getUuid());
        Optional<Clan> victimClan = ClanStorage.getClanForPlayer(victim.getUuid());
        if (killerClan.isEmpty() || victimClan.isEmpty()) return;
        if (killerClan.get().getId().equals(victimClan.get().getId())) return; // no self-score

        UUID warId = WarManager.getWarForClan(killerClan.get().getId());
        if (warId == null) return;
        WarSession session = WarManager.getSession(warId);
        if (session == null) return;

        boolean killerIsA = session.isParticipantA(killer.getUuid());
        WarManager.addPvpScore(warId, killerIsA, 1);
    }
}
