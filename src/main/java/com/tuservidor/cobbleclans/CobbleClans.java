package com.tuservidor.cobbleclans;

import com.tuservidor.cobbleclans.chat.ClanChatManager;
import com.tuservidor.cobbleclans.commands.ClanAdminCommand;
import com.tuservidor.cobbleclans.commands.ClanCommand;
import com.tuservidor.cobbleclans.config.ClansConfig;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.data.MissionStorage;
import com.tuservidor.cobbleclans.events.ClanEventHandler;
import com.tuservidor.cobbleclans.gui.BaseGui;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.mission.MissionManager;
import com.tuservidor.cobbleclans.season.SeasonManager;
import com.tuservidor.cobbleclans.war.ArenaManager;
import com.tuservidor.cobbleclans.war.WarManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * BUG-21 FIX: CobbleClans.server was null between SERVER_STARTED and tick events
 *             because tick events were registered in onInitialize() and could fire
 *             before SERVER_STARTED. Tick handlers now guard against null server.
 *
 * BUG-22 FIX: EXECUTOR.shutdown() on SERVER_STOPPING didn't wait for pending I/O
 *             tasks, causing data loss on restart. Now uses awaitTermination(5s).
 */
public class CobbleClans implements ModInitializer {

    public static final String MOD_ID      = "cobbleclans";
    public static final Logger LOGGER      = LoggerFactory.getLogger(MOD_ID);
    public static final String CONFIG_PATH = "config/cobbleclans/config.json";

    public static MinecraftServer server;
    public static ClansConfig     config = new ClansConfig();

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2,
        r -> { Thread t = new Thread(r, "CobbleClans-IO"); t.setDaemon(true); return t; });

    // Tick counters (instance fields to avoid static state issues on reload)
    private int autosaveTick = 0;
    private int missionTick  = 0;

    @Override
    public void onInitialize() {
        LOGGER.info("[CobbleClans] Initializing...");

        // ── 1. Tick events ────────────────────────────────────────────────────
        ServerTickEvents.END_SERVER_TICK.register(srv -> {
            // BUG-21 FIX: guard null server (tick can fire before SERVER_STARTED)
            if (server == null) return;

            // Autosave every 5 min (6000 ticks)
            if (++autosaveTick >= 6000) {
                autosaveTick = 0;
                runAsync(ClanStorage::triggerAutosave);
            }

            // Mission tick every 1s (20 ticks)
            if (++missionTick >= 20) {
                missionTick = 0;
                MissionManager.tick(srv);
                SeasonManager.tick(srv); // Season uses its own 60s internal counter
            }
        });

        // ── 2. Commands ───────────────────────────────────────────────────────
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> {
            ClanCommand.register(dispatcher);
            ClanAdminCommand.register(dispatcher);
        });

        // ── 3. SERVER_STARTED ─────────────────────────────────────────────────
        ServerLifecycleEvents.SERVER_STARTED.register(srv -> {
            server = srv;
            config.init();
            ClanStorage.loadAll();
            MissionStorage.load();
            ArenaManager.load();
            WarManager.register();
            ClanEventHandler.register();
            LOGGER.info("[CobbleClans] Ready!");
        });

        // ── 4. SERVER_STOPPING ────────────────────────────────────────────────
        ServerLifecycleEvents.SERVER_STOPPING.register(srv -> {
            LOGGER.info("[CobbleClans] Shutting down — saving data...");
            ClanStorage.triggerAutosave();
            MissionStorage.save();
            ArenaManager.save();
            config.save();
            EXECUTOR.shutdown();
            // BUG-22 FIX: wait up to 5s for pending saves to complete
            try {
                if (!EXECUTOR.awaitTermination(5, TimeUnit.SECONDS)) {
                    LOGGER.warn("[CobbleClans] Some I/O tasks did not finish in time.");
                    EXECUTOR.shutdownNow();
                }
            } catch (InterruptedException e) {
                EXECUTOR.shutdownNow();
                Thread.currentThread().interrupt();
            }
            LOGGER.info("[CobbleClans] Shutdown complete.");
        });

        // ── 5. DISCONNECT ─────────────────────────────────────────────────────
        ServerPlayConnectionEvents.DISCONNECT.register((handler, srv) -> {
            var uuid = handler.player.getUuid();
            WarManager.onPlayerDisconnect(uuid);
            ClanChatManager.onDisconnect(uuid);
            // BUG-02 is already fixed in BaseGui.onClosed(), but belt-and-suspenders:
            BaseGui.CLICK_MAPS.remove(uuid);
        });

        // ── 6. CHAT INTERCEPT — clan chat toggle ──────────────────────────────
        // Pattern from staff2 StaffMod: ALLOW_CHAT_MESSAGE returns false to consume.
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            // If the player has clan chat toggled ON, route to clan channel instead.
            // Yarn 1.21.1: SignedMessage uses getContent() not signedContent()
            String text = message.getContent().getString();
            if (text == null || text.isBlank()) return true;
            boolean intercepted = ClanChatManager.intercept(sender, text);
            return !intercepted; // false = consumed (not sent to global chat)
        });

        LOGGER.info("[CobbleClans] Event hooks registered. Waiting for server...");
    }

    public static void runAsync(Runnable task) {
        if (EXECUTOR.isShutdown()) {
            task.run(); // fallback: run synchronously during shutdown
            return;
        }
        EXECUTOR.submit(() -> {
            try {
                task.run();
            } catch (Exception e) {
                ClansLogger.asyncError("runAsync", e);
            }
        });
    }
}
