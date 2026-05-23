package com.tuservidor.cobbleclans.commands;

import com.tuservidor.cobbleclans.chat.ClanChatManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.gui.ClanMainGui;
import com.tuservidor.cobbleclans.gui.ClanRankingsGui;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.*;
import com.tuservidor.cobbleclans.util.TextUtil;
import com.tuservidor.cobbleclans.war.WarManager;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Optional;

public class ClanCommand {

    private ClanCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        var root = CommandManager.literal("clan")
            .executes(ctx -> openMenu(ctx.getSource()))

            .then(CommandManager.literal("menu")
                .executes(ctx -> openMenu(ctx.getSource())))

            .then(CommandManager.literal("top")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayer();
                    if (p == null) return 0;
                    new ClanRankingsGui(p).open();
                    return 1;
                }))

            .then(CommandManager.literal("create")
                .then(CommandManager.argument("nombre", StringArgumentType.word())
                    .then(CommandManager.argument("tag", StringArgumentType.word())
                        .executes(ctx -> createClan(ctx.getSource(),
                            StringArgumentType.getString(ctx, "nombre"),
                            StringArgumentType.getString(ctx, "tag"))))))

            .then(CommandManager.literal("invite")
                .then(CommandManager.argument("jugador", StringArgumentType.word())
                    .executes(ctx -> invitePlayer(ctx.getSource(),
                        StringArgumentType.getString(ctx, "jugador")))))

            .then(CommandManager.literal("join")
                .then(CommandManager.argument("clan", StringArgumentType.greedyString())
                    .executes(ctx -> joinClan(ctx.getSource(),
                        StringArgumentType.getString(ctx, "clan")))))

            .then(CommandManager.literal("leave")
                .executes(ctx -> leaveClan(ctx.getSource())))

            .then(CommandManager.literal("kick")
                .then(CommandManager.argument("jugador", StringArgumentType.word())
                    .executes(ctx -> kickPlayer(ctx.getSource(),
                        StringArgumentType.getString(ctx, "jugador")))))

            .then(CommandManager.literal("promote")
                .then(CommandManager.argument("jugador", StringArgumentType.word())
                    .executes(ctx -> changeRank(ctx.getSource(),
                        StringArgumentType.getString(ctx, "jugador"), true))))

            .then(CommandManager.literal("demote")
                .then(CommandManager.argument("jugador", StringArgumentType.word())
                    .executes(ctx -> changeRank(ctx.getSource(),
                        StringArgumentType.getString(ctx, "jugador"), false))))

            .then(CommandManager.literal("war")
                .then(CommandManager.argument("clan", StringArgumentType.greedyString())
                    .executes(ctx -> declareWar(ctx.getSource(),
                        StringArgumentType.getString(ctx, "clan")))))

            .then(CommandManager.literal("waraccept")
                .executes(ctx -> acceptWar(ctx.getSource())))

            .then(CommandManager.literal("wardecline")
                .executes(ctx -> declineWar(ctx.getSource())))

            .then(CommandManager.literal("info")
                .then(CommandManager.argument("clan", StringArgumentType.greedyString())
                    .executes(ctx -> clanInfo(ctx.getSource(),
                        StringArgumentType.getString(ctx, "clan")))))

            .then(CommandManager.literal("disband")
                .then(CommandManager.literal("confirm")
                    .executes(ctx -> disbandClan(ctx.getSource()))))

            .then(CommandManager.literal("setdesc")
                .then(CommandManager.argument("descripcion", StringArgumentType.greedyString())
                    .executes(ctx -> setDescription(ctx.getSource(),
                        StringArgumentType.getString(ctx, "descripcion")))))

            .then(CommandManager.literal("setemblema")
                .then(CommandManager.argument("material", StringArgumentType.word())
                    .executes(ctx -> setEmblem(ctx.getSource(),
                        StringArgumentType.getString(ctx, "material")))))

            .then(CommandManager.literal("board")
                .then(CommandManager.literal("post")
                    .then(CommandManager.argument("mensaje", StringArgumentType.greedyString())
                        .executes(ctx -> postBoardMessage(ctx.getSource(),
                            StringArgumentType.getString(ctx, "mensaje"))))))

            // ── Clan chat ──────────────────────────────────────────────────────
            // /clan chat → toggle ON/OFF
            .then(CommandManager.literal("chat")
                .executes(ctx -> toggleClanChat(ctx.getSource()))
                // /clan chat <mensaje> → send one-off message without toggling
                .then(CommandManager.argument("mensaje", StringArgumentType.greedyString())
                    .executes(ctx -> sendClanChatDirect(ctx.getSource(),
                        StringArgumentType.getString(ctx, "mensaje")))))

            // /cc → alias for toggle (quick access like /sc in staff2)
            ;

        dispatcher.register(root);
        // Named aliases
        dispatcher.register(CommandManager.literal("clanes")
            .executes(ctx -> openMenu(ctx.getSource())));
        // Quick clan-chat alias: /cc <msg> or /cc to toggle
        dispatcher.register(CommandManager.literal("cc")
            .executes(ctx -> toggleClanChat(ctx.getSource()))
            .then(CommandManager.argument("mensaje", StringArgumentType.greedyString())
                .executes(ctx -> sendClanChatDirect(ctx.getSource(),
                    StringArgumentType.getString(ctx, "mensaje")))));
    }

    // ── Handlers ──────────────────────────────────────────────────────────────

    private static int openMenu(ServerCommandSource src) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        Optional<Clan> clan = ClanStorage.getClanForPlayer(p.getUuid());
        if (clan.isEmpty()) {
            p.sendMessage(Text.literal(TextUtil.colorize(
                CobbleClans.config.getPrefix() + "&cNo perteneces a ningún clan. Usa &f/clan create <nombre> <tag>")));
            return 0;
        }
        new ClanMainGui(p, clan.get()).open();
        return 1;
    }

    private static int createClan(ServerCommandSource src, String name, String tag) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        if (ClanStorage.playerHasClan(p.getUuid())) {
            return err(p, prefix + "&cYa perteneces a un clan.");
        }
        if (name.length() < CobbleClans.config.getMinNameLength()
                || name.length() > CobbleClans.config.getMaxNameLength()) {
            return err(p, prefix + "&cNombre inválido (3-24 chars).");
        }
        if (tag.length() < CobbleClans.config.getMinTagLength()
                || tag.length() > CobbleClans.config.getMaxTagLength()) {
            return err(p, prefix + "&cTag inválido (2-6 chars).");
        }
        if (ClanStorage.findByName(name).isPresent()) {
            return err(p, prefix + "&cYa existe un clan con ese nombre.");
        }

        Clan clan = new Clan(name, tag, "shield", p.getUuid(), p.getName().getString());
        ClanStorage.save(clan);
        ClansLogger.clanCreated(name, p.getName().getString());
        p.sendMessage(Text.literal(TextUtil.colorize(
            prefix + "&a¡Clan &6" + name + " &a[" + tag + "] &acreado!")));
        new ClanMainGui(p, clan).open();
        return 1;
    }

    private static int invitePlayer(ServerCommandSource src, String targetName) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");

        Clan clan = clanOpt.get();
        ClanMember me = clan.getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canInvite()) return err(p, prefix + "&cSin permiso.");

        if (clan.getMembers().size() >= CobbleClans.config.getMaxClanMembers())
            return err(p, prefix + "&cEl clan está lleno.");

        ServerPlayerEntity target = CobbleClans.server.getPlayerManager().getPlayer(targetName);
        if (target == null) return err(p, prefix + "&cJugador no encontrado o no conectado.");
        if (ClanStorage.playerHasClan(target.getUuid()))
            return err(p, prefix + "&cEse jugador ya tiene clan.");

        // Send invitation message with accept button
        p.sendMessage(Text.literal(TextUtil.colorize(
            prefix + "&7Invitación enviada a &f" + targetName)));
        target.sendMessage(Text.literal(TextUtil.colorize(
            prefix + "&6" + p.getName().getString() + " &7te invita al clan &6" + clan.getName()
            + "&7. Usa &f/clan join " + clan.getName() + " &7para unirte.")));

        ClansLogger.adminAction(p.getName().getString(), "INVITED " + targetName + " to " + clan.getName());
        return 1;
    }

    private static int joinClan(ServerCommandSource src, String clanName) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        if (ClanStorage.playerHasClan(p.getUuid())) return err(p, prefix + "&cYa tienes clan.");
        Optional<Clan> clanOpt = ClanStorage.findByName(clanName);
        if (clanOpt.isEmpty()) return err(p, prefix + "&cClan no encontrado.");
        Clan clan = clanOpt.get();
        if (!clan.isOpen()) return err(p, prefix + "&cEse clan no acepta solicitudes abiertas.");
        if (clan.getMembers().size() >= CobbleClans.config.getMaxClanMembers())
            return err(p, prefix + "&cEl clan está lleno.");

        ClanMember member = new ClanMember(p.getUuid(), p.getName().getString(), ClanRank.RECLUTA);
        clan.addMember(member);
        ClanStorage.save(clan);
        ClansLogger.memberJoined(p.getName().getString(), clan.getName());
        p.sendMessage(Text.literal(TextUtil.colorize(
            prefix + "&a¡Te uniste al clan &6" + clan.getName() + "&a!")));
        notifyClanOnline(clan, "&7" + p.getName().getString() + " se unió al clan.");
        return 1;
    }

    private static int leaveClan(ServerCommandSource src) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        Clan clan = clanOpt.get();
        ClanMember me = clan.getMember(p.getUuid()).orElse(null);
        if (me != null && me.getRank() == ClanRank.LIDER && clan.getMembers().size() > 1)
            return err(p, prefix + "&cTransfiere el liderazgo antes de salir (/clan promote <jugador>).");

        clan.removeMember(p.getUuid());
        ClanStorage.unbindPlayer(p.getUuid());
        if (clan.getMembers().isEmpty()) {
            ClanStorage.delete(clan.getId());
            ClansLogger.clanDisbanded(clan.getName(), p.getName().getString());
        } else {
            ClanStorage.save(clan);
        }
        ClansLogger.memberLeft(p.getName().getString(), clan.getName());
        p.sendMessage(Text.literal(TextUtil.colorize(prefix + "&7Saliste del clan &6" + clan.getName())));
        return 1;
    }

    private static int kickPlayer(ServerCommandSource src, String targetName) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        Clan clan = clanOpt.get();
        ClanMember me = clan.getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canKick()) return err(p, prefix + "&cSin permiso.");

        Optional<ClanMember> targetOpt = clan.getMembers().stream()
            .filter(m -> m.getName().equalsIgnoreCase(targetName)).findFirst();
        if (targetOpt.isEmpty()) return err(p, prefix + "&cJugador no encontrado en el clan.");
        ClanMember target = targetOpt.get();
        if (!me.getRank().outranks(target.getRank())) return err(p, prefix + "&cNo puedes expulsar a alguien de mayor rango.");

        clan.removeMember(target.getUuid());
        ClanStorage.unbindPlayer(target.getUuid());
        ClanStorage.save(clan);
        ClansLogger.memberKicked(target.getName(), p.getName().getString(), clan.getName());
        p.sendMessage(Text.literal(TextUtil.colorize(prefix + "&c" + target.getName() + " expulsado.")));

        ServerPlayerEntity kicked = CobbleClans.server.getPlayerManager().getPlayer(target.getUuid());
        if (kicked != null) kicked.sendMessage(Text.literal(TextUtil.colorize(
            prefix + "&c¡Fuiste expulsado del clan &6" + clan.getName() + "&c!")));
        return 1;
    }

    private static int changeRank(ServerCommandSource src, String targetName, boolean promote) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        Clan clan = clanOpt.get();
        ClanMember me = clan.getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canManageRanks()) return err(p, prefix + "&cSin permiso.");

        Optional<ClanMember> targetOpt = clan.getMembers().stream()
            .filter(m -> m.getName().equalsIgnoreCase(targetName)).findFirst();
        if (targetOpt.isEmpty()) return err(p, prefix + "&cJugador no encontrado en el clan.");
        ClanMember target = targetOpt.get();

        ClanRank[] ranks = ClanRank.values();
        ClanRank current = target.getRank();
        int idx = -1;
        for (int i = 0; i < ranks.length; i++) if (ranks[i] == current) { idx = i; break; }
        if (idx < 0) return 0;

        ClanRank newRank;
        if (promote && idx > 0) newRank = ranks[idx - 1];
        else if (!promote && idx < ranks.length - 1) newRank = ranks[idx + 1];
        else return err(p, prefix + "&cNo se puede cambiar más el rango.");

        if (!me.getRank().outranks(newRank)) return err(p, prefix + "&cNo puedes asignar un rango igual o mayor al tuyo.");

        target.setRank(newRank);
        ClanStorage.save(clan);
        ClansLogger.rankChanged(target.getName(), newRank.name(), p.getName().getString(), clan.getName());
        p.sendMessage(Text.literal(TextUtil.colorize(
            prefix + "&f" + target.getName() + " ahora es " + newRank.formatted())));
        return 1;
    }

    private static int declareWar(ServerCommandSource src, String clanName) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        Optional<Clan> myOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (myOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        Clan my = myOpt.get();
        ClanMember me = my.getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canDeclareWar()) return err(p, prefix + "&cSin permiso (requiere SUBLÍDER+).");

        Optional<Clan> enemyOpt = ClanStorage.findByName(clanName);
        if (enemyOpt.isEmpty()) return err(p, prefix + "&cClan no encontrado.");
        Clan enemy = enemyOpt.get();
        if (enemy.getId().equals(my.getId())) return err(p, prefix + "&cNo puedes declararte guerra a ti mismo.");

        long onlineCount = my.getMembers().stream()
            .filter(m -> CobbleClans.server.getPlayerManager().getPlayer(m.getUuid()) != null).count();
        if (onlineCount < CobbleClans.config.getWarMinMembersOnline())
            return err(p, prefix + "&cNecesitas al menos "
                + CobbleClans.config.getWarMinMembersOnline() + " miembros online.");

        String error = WarManager.challengeClan(my.getId(), enemy.getId());
        if (error != null) return err(p, prefix + error);
        return 1;
    }

    private static int acceptWar(ServerCommandSource src) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        ClanMember me = clanOpt.get().getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canDeclareWar()) return err(p, prefix + "&cSin permiso.");
        if (!WarManager.acceptWar(clanOpt.get().getId()))
            return err(p, prefix + "&cNo hay guerra pendiente de aceptar.");
        return 1;
    }

    private static int declineWar(ServerCommandSource src) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        if (!WarManager.declineWar(clanOpt.get().getId()))
            return err(p, prefix + "&cNo hay guerra pendiente de rechazar.");
        return 1;
    }

    private static int clanInfo(ServerCommandSource src, String clanName) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();
        Optional<Clan> opt = ClanStorage.findByName(clanName);
        if (opt.isEmpty()) return err(p, prefix + "&cClan no encontrado.");
        Clan c = opt.get();
        p.sendMessage(Text.literal(TextUtil.colorize(
            "&6&l" + c.getName() + " &7[" + c.getTag() + "]\n"
            + "&7Nivel: &e" + c.getLevel() + " &8| &7Score: &6" + c.getStats().getRankingScore(c.getLevel()) + "\n"
            + "&7Miembros: &f" + c.getMembers().size() + "\n"
            + "&7Guerras ganadas: &a" + c.getStats().getWarsWon() + " &7/ &cPerdidas: " + c.getStats().getWarsLost() + "\n"
            + "&7Descripción: &f" + (c.getDescription().isBlank() ? "Ninguna" : c.getDescription()))));
        return 1;
    }

    private static int disbandClan(ServerCommandSource src) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        Clan clan = clanOpt.get();
        ClanMember me = clan.getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canDisband()) return err(p, prefix + "&cSin permiso (solo LÍDER).");

        clan.getMembers().forEach(m -> ClanStorage.unbindPlayer(m.getUuid()));
        ClanStorage.delete(clan.getId());
        ClansLogger.clanDisbanded(clan.getName(), p.getName().getString());
        p.sendMessage(Text.literal(TextUtil.colorize(
            prefix + "&cClan &6" + clan.getName() + " &cdisuelto.")));
        notifyClanOnline(clan, "&cEl clan ha sido disuelto.");
        return 1;
    }

    private static int setDescription(ServerCommandSource src, String desc) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return 0;
        Clan clan = clanOpt.get();
        clan.setDescription(desc.substring(0, Math.min(desc.length(), 100)));
        ClanStorage.save(clan);
        p.sendMessage(Text.literal(TextUtil.colorize(
            CobbleClans.config.getPrefix() + "&aDescripción actualizada.")));
        return 1;
    }

    private static int setEmblem(ServerCommandSource src, String material) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return 0;
        Clan clan = clanOpt.get();
        ClanMember me = clan.getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canEditSettings()) return 0;
        clan.setEmblem(material.toLowerCase());
        ClanStorage.save(clan);
        p.sendMessage(Text.literal(TextUtil.colorize(
            CobbleClans.config.getPrefix() + "&aEmblema cambiado a: &f" + material)));
        return 1;
    }

    private static int postBoardMessage(ServerCommandSource src, String msg) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        if (clanOpt.isEmpty()) return err(p, prefix + "&cNo tienes clan.");
        Clan clan = clanOpt.get();
        ClanMember me = clan.getMember(p.getUuid()).orElse(null);
        if (me == null || !me.getRank().canEditBoard()) return err(p, prefix + "&cSin permiso.");

        long ttl = CobbleClans.config.getBoardMessageTtlDays() * 86_400_000L;
        BoardMessage bm = new BoardMessage(p.getName().getString(), msg,
            BoardMessage.Priority.NORMAL, BoardMessage.Type.ANNOUNCEMENT, ttl);
        clan.addBoardMessage(bm);
        ClanStorage.save(clan);
        p.sendMessage(Text.literal(TextUtil.colorize(prefix + "&aMensaje publicado en el tablón.")));
        return 1;
    }

    private static int toggleClanChat(ServerCommandSource src) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        if (!ClanStorage.playerHasClan(p.getUuid())) {
            return err(p, prefix + "&cNo perteneces a ningún clan.");
        }

        boolean nowOn = ClanChatManager.toggle(p.getUuid());
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(p.getUuid());
        String clanName = clanOpt.map(Clan::getName).orElse("?");

        if (nowOn) {
            p.sendMessage(Text.literal(TextUtil.colorize(
                "&8[&6" + (clanOpt.map(Clan::getTag).orElse("CLAN")) + "&8] "
                + "&a&lChat de clan ACTIVADO\n"
                + "&7Tus mensajes solo serán visibles para tu clan.\n"
                + "&7Usa &f/cc &7o &f/clan chat &7para desactivarlo.")));
        } else {
            p.sendMessage(Text.literal(TextUtil.colorize(
                "&8[&6" + (clanOpt.map(Clan::getTag).orElse("CLAN")) + "&8] "
                + "&c&lChat de clan DESACTIVADO\n"
                + "&7Volviendo al chat global.")));
        }

        ClansLogger.clanChatToggle(p.getName().getString(), clanName, nowOn);
        return 1;
    }

    private static int sendClanChatDirect(ServerCommandSource src, String msg) {
        ServerPlayerEntity p = src.getPlayer();
        if (p == null) return 0;
        String prefix = CobbleClans.config.getPrefix();

        if (!ClanStorage.playerHasClan(p.getUuid())) {
            return err(p, prefix + "&cNo perteneces a ningún clan.");
        }
        if (msg.isBlank()) return err(p, prefix + "&cEl mensaje no puede estar vacío.");

        ClanChatManager.sendClanMessage(p, msg);
        return 1;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static int err(ServerPlayerEntity p, String msg) {
        p.sendMessage(Text.literal(TextUtil.colorize(msg)));
        return 0;
    }

    private static void notifyClanOnline(Clan clan, String msg) {
        clan.getMembers().forEach(m -> {
            ServerPlayerEntity online = CobbleClans.server.getPlayerManager().getPlayer(m.getUuid());
            if (online != null) online.sendMessage(Text.literal(TextUtil.colorize(
                CobbleClans.config.getPrefix() + msg)));
        });
    }
}
