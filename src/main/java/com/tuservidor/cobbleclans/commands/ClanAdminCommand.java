package com.tuservidor.cobbleclans.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.data.MissionStorage;
import com.tuservidor.cobbleclans.gui.admin.AdminMainGui;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.mission.MissionType;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMission;
import com.tuservidor.cobbleclans.model.VaultReward;
import com.tuservidor.cobbleclans.season.SeasonManager;
import com.tuservidor.cobbleclans.util.TextUtil;
import com.tuservidor.cobbleclans.war.Arena;
import com.tuservidor.cobbleclans.war.ArenaManager;
import com.tuservidor.cobbleclans.war.WarManager;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

public class ClanAdminCommand {

    private static final String PERM = "cobbleclans.admin";

    private ClanAdminCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {

        var root = CommandManager.literal("clanadmin")
            .requires(src -> src.hasPermissionLevel(2) || hasAdminPerm(src))
            .executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayer();
                if (p == null) return 0;
                new AdminMainGui(p).open();
                return 1;
            })

            // season end
            .then(CommandManager.literal("season")
                .then(CommandManager.literal("end")
                    .executes(ctx -> {
                        SeasonManager.endSeason(ctx.getSource().getServer());
                        ClansLogger.adminAction(srcName(ctx.getSource()), "SEASON_END");
                        send(ctx.getSource(), "&aTemporada terminada.");
                        return 1;
                    }))
                .then(CommandManager.literal("reset")
                    .executes(ctx -> {
                        ClanStorage.getAllClans().forEach(c -> {
                            c.getStats().reset();
                            ClanStorage.save(c);
                        });
                        ClansLogger.adminAction(srcName(ctx.getSource()), "SEASON_RESET");
                        send(ctx.getSource(), "&aEstadísticas de temporada reseteadas.");
                        return 1;
                    })))

            // war cancel
            .then(CommandManager.literal("war")
                .then(CommandManager.literal("cancel")
                    .then(CommandManager.argument("clan", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "clan");
                            Optional<Clan> opt = ClanStorage.findByName(name);
                            if (opt.isEmpty()) {
                                send(ctx.getSource(), "&cClan no encontrado.");
                                return 0;
                            }
                            var warId = WarManager.getWarForClan(opt.get().getId());
                            if (warId == null) {
                                send(ctx.getSource(), "&cEse clan no está en guerra.");
                                return 0;
                            }
                            ClansLogger.adminAction(srcName(ctx.getSource()), "WAR_CANCEL " + name);
                            send(ctx.getSource(), "&aGuerra cancelada.");
                            return 1;
                        }))))

            // clan delete / setlevel
            .then(CommandManager.literal("clan")
                .then(CommandManager.literal("delete")
                    .then(CommandManager.argument("nombre", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "nombre");
                            Optional<Clan> opt = ClanStorage.findByName(name);
                            if (opt.isEmpty()) {
                                send(ctx.getSource(), "&cClan no encontrado.");
                                return 0;
                            }
                            Clan c = opt.get();
                            c.getMembers().forEach(m -> ClanStorage.unbindPlayer(m.getUuid()));
                            ClanStorage.delete(c.getId());
                            ClansLogger.adminAction(srcName(ctx.getSource()), "DELETE_CLAN " + name);
                            send(ctx.getSource(), "&aClan eliminado.");
                            return 1;
                        })))
                .then(CommandManager.literal("setlevel")
                    .then(CommandManager.argument("clan", StringArgumentType.word())
                        .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 50))
                            .executes(ctx -> {
                                String name = StringArgumentType.getString(ctx, "clan");
                                int lvl = IntegerArgumentType.getInteger(ctx, "level");
                                Optional<Clan> opt = ClanStorage.findByName(name);
                                if (opt.isEmpty()) {
                                    send(ctx.getSource(), "&cClan no encontrado.");
                                    return 0;
                                }
                                opt.get().setLevel(lvl);
                                ClanStorage.save(opt.get());
                                ClansLogger.adminAction(srcName(ctx.getSource()),
                                    "SET_LEVEL " + name + "=" + lvl);
                                send(ctx.getSource(), "&aNivel de " + name + " = " + lvl);
                                return 1;
                            })))))

            // mission create / delete
            .then(CommandManager.literal("mission")
                .then(CommandManager.literal("create")
                    .then(CommandManager.argument("tipo", StringArgumentType.word())
                        .then(CommandManager.argument("objetivo", IntegerArgumentType.integer(1))
                            .then(CommandManager.argument("rewardCoins", IntegerArgumentType.integer(0))
                                .executes(ctx -> {
                                    String typeStr = StringArgumentType.getString(ctx, "tipo").toUpperCase();
                                    int target = IntegerArgumentType.getInteger(ctx, "objetivo");
                                    int coins  = IntegerArgumentType.getInteger(ctx, "rewardCoins");
                                    MissionType type;
                                    try {
                                        type = MissionType.valueOf(typeStr);
                                    } catch (IllegalArgumentException e) {
                                        send(ctx.getSource(), "&cTipo inválido: PVP CAPTURE BOSS GATHER EXPLORE EVENT WAR COMMUNITY");
                                        return 0;
                                    }
                                    VaultReward reward = new VaultReward(coins, 0, 0, 0, "");
                                    ClanMission mission = new ClanMission(
                                        "Misión " + type.getDisplayName(),
                                        "Completa el objetivo de " + type.getDisplayName(),
                                        type, ClanMission.Difficulty.MEDIUM,
                                        target, reward, null);
                                    MissionStorage.addMission(mission);
                                    ClansLogger.adminAction(srcName(ctx.getSource()),
                                        "CREATE_MISSION " + typeStr);
                                    send(ctx.getSource(), "&aMisión creada: " + mission.getTitle());
                                    return 1;
                                })))))
                .then(CommandManager.literal("delete")
                    .then(CommandManager.argument("titulo", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String title = StringArgumentType.getString(ctx, "titulo");
                            MissionStorage.getAll().stream()
                                .filter(m -> m.getTitle().equalsIgnoreCase(title))
                                .findFirst()
                                .ifPresent(m -> {
                                    MissionStorage.removeMission(m.getId());
                                    ClansLogger.adminAction(srcName(ctx.getSource()),
                                        "DELETE_MISSION " + title);
                                });
                            send(ctx.getSource(), "&aMisión eliminada.");
                            return 1;
                        }))))

            // arena create / spawn
            .then(CommandManager.literal("arena")
                .then(CommandManager.literal("create")
                    .then(CommandManager.argument("nombre", StringArgumentType.word())
                        .then(CommandManager.argument("mundo", StringArgumentType.word())
                            .executes(ctx -> {
                                String name  = StringArgumentType.getString(ctx, "nombre");
                                String world = StringArgumentType.getString(ctx, "mundo");
                                Arena arena  = new Arena(name, world);
                                ArenaManager.addArena(arena);
                                ClansLogger.adminAction(srcName(ctx.getSource()),
                                    "CREATE_ARENA " + name);
                                send(ctx.getSource(),
                                    "&aArena '" + name + "' creada. Configura spawns con /clanadmin arena spawn");
                                return 1;
                            }))))
                .then(CommandManager.literal("spawn")
                    .then(CommandManager.argument("arena", StringArgumentType.word())
                        .then(CommandManager.argument("tipo", StringArgumentType.word())
                            .then(CommandManager.argument("equipo", StringArgumentType.word())
                                .executes(ctx -> arenaSpawn(ctx.getSource(),
                                    StringArgumentType.getString(ctx, "arena"),
                                    StringArgumentType.getString(ctx, "tipo"),
                                    StringArgumentType.getString(ctx, "equipo"))))))))

            // reload
            .then(CommandManager.literal("reload")
                .executes(ctx -> {
                    CobbleClans.config.reload();
                    ClansLogger.adminAction(srcName(ctx.getSource()), "RELOAD_CONFIG");
                    send(ctx.getSource(), "&aConfiguración recargada.");
                    return 1;
                }));

        dispatcher.register(root);
    }

    // ── Subcommand handlers ────────────────────────────────────────────────────

    private static int arenaSpawn(ServerCommandSource src,
                                   String arenaName, String tipo, String equipo) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) {
            send(src, "&cSolo jugadores pueden usar este comando.");
            return 0;
        }
        Optional<Arena> opt = ArenaManager.getByName(arenaName);
        if (opt.isEmpty()) {
            send(src, "&cArena no encontrada: " + arenaName);
            return 0;
        }
        Arena arena = opt.get();
        BlockPos pos = p.getBlockPos();
        boolean teamA = equipo.equalsIgnoreCase("a");

        if (tipo.equalsIgnoreCase("lobby")) {
            if (teamA) arena.getLobbySpawnsA().add(pos);
            else       arena.getLobbySpawnsB().add(pos);
        } else if (tipo.equalsIgnoreCase("pvp")) {
            if (teamA) arena.getPvpSpawnsA().add(pos);
            else       arena.getPvpSpawnsB().add(pos);
        } else if (tipo.equalsIgnoreCase("pokemon")) {
            if (teamA) arena.getPokemonSpawnsA().add(pos);
            else       arena.getPokemonSpawnsB().add(pos);
        } else {
            send(src, "&cTipo inválido. Usa: lobby / pvp / pokemon");
            return 0;
        }

        ArenaManager.save();
        ClansLogger.adminAction(p.getName().getString(),
            "SET_SPAWN " + arenaName + " " + tipo + " " + equipo + " " + pos);
        send(src, "&aSpawn " + tipo + " (equipo " + equipo.toUpperCase() + ") guardado en " + arenaName + " @ " + pos.toShortString());
        return 1;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static boolean hasAdminPerm(ServerCommandSource src) {
        try {
            var api = net.luckperms.api.LuckPermsProvider.get();
            if (src.getPlayer() == null) return false;
            var user = api.getUserManager().getUser(src.getPlayer().getUuid());
            return user != null && user.getCachedData().getPermissionData()
                .checkPermission(PERM).asBoolean();
        } catch (Exception e) {
            return false;
        }
    }

    private static void send(ServerCommandSource src, String msg) {
        src.sendFeedback(() -> Text.literal(TextUtil.colorize(
            CobbleClans.config.getPrefix() + msg)), false);
    }

    private static String srcName(ServerCommandSource src) {
        return src.getName();
    }
}
