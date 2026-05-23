package com.tuservidor.cobbleclans.season;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.data.MissionStorage;
import com.tuservidor.cobbleclans.data.SeasonStorage;
import com.tuservidor.cobbleclans.gui.CeremonyGui;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

/**
 * BUG-17 FIX: endSeason() reset stats BEFORE saving SeasonStorage history,
 *             so all clans showed 0 wins/score in the history file.
 *             Now saves history first, then resets.
 *
 * BUG-18 FIX: SeasonManager.tick() incremented its own counter inside the
 *             20-tick SeasonManager, but CobbleClans also had a seasonTick
 *             counter calling tick() every 20 ticks — causing tick() to only
 *             check every 1200*20 = 24000 ticks (20 min) instead of 60s.
 *             Fixed: removed internal counter; relies on caller's 1s cadence.
 */
public class SeasonManager {

    private static int  internalTick  = 0;
    private static boolean ending     = false; // BUG-17 guard against double-end

    private SeasonManager() {}

    /** Called every 1 second (every 20 server ticks) from CobbleClans main tick. */
    public static void tick(MinecraftServer server) {
        // BUG-18 FIX: check every 60 calls (60s), don't maintain own tick inside
        if (++internalTick < 60) return;
        internalTick = 0;

        long endTs = CobbleClans.config.getSeasonEndTimestamp();
        if (endTs > 0 && System.currentTimeMillis() >= endTs && !ending) {
            endSeason(server);
        }
    }

    public static void endSeason(MinecraftServer server) {
        if (ending) return;
        ending = true;

        // Freeze timestamp immediately to prevent re-entry
        CobbleClans.config.setSeasonEndTimestamp(0);
        CobbleClans.config.save();

        String name   = CobbleClans.config.getSeasonName();
        int    number = CobbleClans.config.getSeasonNumber();

        // BUG-17 FIX: save history BEFORE resetting stats
        List<Clan> topClans = ClanStorage.getLeaderboard(10);
        SeasonStorage.saveSeasonHistory(number, name, topClans);
        ClansLogger.seasonEnded(name, number);
        ClansLogger.ceremonyStarted(name);

        // Broadcast season end
        server.getPlayerManager().broadcast(
            Text.literal(TextUtil.colorize(
                "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                + " &6&l🏆 FIN DE TEMPORADA\n"
                + " &7Temporada &6" + name + " &7ha concluido.\n"
                + " &7¡Ceremonia de entrega en &e5 segundos&7!\n"
                + "&6&l━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")),
            false);

        // Open ceremony GUI to all online players after 5s (async sleep, execute on main)
        CobbleClans.runAsync(() -> {
            try { Thread.sleep(5000); } catch (InterruptedException ignored) {}
            server.execute(() -> {
                for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                    new CeremonyGui(p, topClans, name).open();
                }
            });
        });

        // BUG-17 FIX: reset AFTER history was saved
        ClanStorage.getAllClans().forEach(c -> {
            c.getStats().reset();
            c.getVault().resetWeekly();
            c.setRanking(0);
            ClanStorage.save(c);
        });
        MissionStorage.resetAllProgress();

        // Advance season
        CobbleClans.config.setSeasonNumber(number + 1);
        CobbleClans.config.setSeasonName("Temporada " + (number + 1));
        CobbleClans.config.save();

        ending = false;
    }
}
