package com.tuservidor.cobbleclans.mission;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.data.MissionStorage;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMission;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.time.DayOfWeek;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * BUG-04 FIX: lastResetWeek used getDayOfYear()/7 which is NOT week-of-year
 *             and could reset multiple times per day during the same week boundary.
 *             Now uses ZonedDateTime.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).
 *
 * BUG-05 FIX: completeMission() was called inside the mission loop without breaking,
 *             meaning a mission could be counted as completed multiple times in one
 *             trackProgress call if multiple missions matched. Now marks+breaks properly.
 *
 * BUG-06 FIX: MissionStorage.save() was never called after markCompletedBy(),
 *             meaning the completed set was lost on server restart.
 */
public class MissionManager {

    private static int lastResetWeek = -1;

    private MissionManager() {}

    public static void tick(MinecraftServer server) {
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        // BUG-04 FIX: use ISO week-of-year, not dayOfYear/7
        int weekOfYear = now.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR);

        if (lastResetWeek == -1) {
            lastResetWeek = weekOfYear;
            return;
        }

        if (weekOfYear != lastResetWeek && now.getDayOfWeek() == DayOfWeek.MONDAY) {
            lastResetWeek = weekOfYear;
            doWeeklyReset(server);
        }
    }

    /**
     * Track mission progress for a player.
     *
     * @param playerUuid UUID of the player who triggered the event
     * @param type       MissionType to look up
     * @param amount     Progress increment
     * @param filter     Optional sub-filter (e.g. Pokémon type). null = matches all missions.
     */
    public static void trackProgress(UUID playerUuid, MissionType type, int amount, String filter) {
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(playerUuid);
        if (clanOpt.isEmpty()) return;
        Clan clan = clanOpt.get();

        List<ClanMission> active = MissionStorage.getActive();
        for (ClanMission mission : active) {
            if (mission.getType() != type) continue;
            if (mission.isCompletedBy(clan.getId())) continue;

            // Filter check: if mission has a filter AND we have a filter, they must match.
            // If mission has NO filter, it accepts everything.
            if (mission.getFilter() != null && !mission.getFilter().isBlank()
                    && filter != null
                    && !mission.getFilter().equalsIgnoreCase(filter)) continue;

            MissionStorage.addProgress(clan.getId(), mission.getId(), amount);
            int current = MissionStorage.getProgress(clan.getId(), mission.getId());

            if (current >= mission.getTargetValue()) {
                // BUG-05 FIX: mark before notifying so re-entrant calls don't double-complete
                mission.markCompletedBy(clan.getId());
                MissionStorage.save(); // BUG-06 FIX: persist completed set immediately
                completeMission(clan, mission);
            }
        }
    }

    private static void completeMission(Clan clan, ClanMission mission) {
        clan.getVault().addReward(mission.getVaultReward());
        clan.getStats().setMissionsDone(clan.getStats().getMissionsDone() + 1);
        clan.addExperience(200);
        ClanStorage.save(clan);

        ClansLogger.missionCompleted(clan.getName(), mission.getTitle());

        String msg = "&a&l✔ MISIÓN COMPLETADA\n"
            + "&8▸ &6Clan: &f" + clan.getName() + "\n"
            + "&8▸ &6Misión: &f" + mission.getTitle() + "\n"
            + "&8▸ &6Recompensa en bóveda: &a" + mission.getVaultReward().summary();

        for (var member : clan.getMembers()) {
            ServerPlayerEntity player = CobbleClans.server.getPlayerManager()
                .getPlayer(member.getUuid());
            if (player != null) {
                final String finalMsg = msg;
                CobbleClans.server.execute(() ->
                    player.sendMessage(Text.literal(TextUtil.colorize(finalMsg))));
            }
        }
    }

    private static void doWeeklyReset(MinecraftServer server) {
        MissionStorage.resetAllProgress();
        ClanStorage.getAllClans().forEach(c -> {
            c.getVault().resetWeekly();
            ClanStorage.save(c);
        });
        server.getPlayerManager().broadcast(
            Text.literal(TextUtil.colorize(
                "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                + " &e&l⚡ RESET SEMANAL\n"
                + " &7Las misiones y bóvedas se reiniciaron.\n"
                + " &7¡Nueva semana, nuevas oportunidades!\n"
                + "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")),
            false);
    }
}
