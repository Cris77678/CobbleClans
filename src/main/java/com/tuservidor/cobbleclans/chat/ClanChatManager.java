package com.tuservidor.cobbleclans.chat;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ClanChatManager — handles the clan-only chat channel.
 *
 * Toggle state is kept in memory (ConcurrentHashSet) and persisted
 * to ClanStorage as part of ClanMember (clanChatToggled field).
 * This mirrors the DataStore.staffChatToggle pattern from staff2.
 *
 * Message format:
 *   &8[&6CLAN&8] &6[TAG] &7<Rango> &f<Jugador>&7: &e<mensaje>
 *
 * When a player has the toggle ON, their chat packet is consumed
 * (returns false from ALLOW_CHAT_MESSAGE) and the message is
 * broadcast only to online clan members.
 */
public class ClanChatManager {

    /** In-memory set of UUIDs that have clan chat toggle ON. */
    private static final Set<UUID> toggled =
        Collections.newSetFromMap(new ConcurrentHashMap<>());

    private ClanChatManager() {}

    // ── Toggle API ────────────────────────────────────────────────────────────

    public static boolean isToggled(UUID uuid) {
        return toggled.contains(uuid);
    }

    /**
     * Toggle clan chat on/off for a player.
     * Returns the NEW state (true = enabled).
     */
    public static boolean toggle(UUID uuid) {
        boolean nowOn;
        if (toggled.contains(uuid)) {
            toggled.remove(uuid);
            nowOn = false;
        } else {
            toggled.add(uuid);
            nowOn = true;
        }
        return nowOn;
    }

    /** Force-set the toggle state (used when loading from storage). */
    public static void setState(UUID uuid, boolean on) {
        if (on) toggled.add(uuid);
        else    toggled.remove(uuid);
    }

    /** Clear toggle on disconnect (auto-reset) — optional, kept for clean state. */
    public static void onDisconnect(UUID uuid) {
        // We intentionally keep toggle across reconnects (persisted in member data)
        // so this is a no-op. Remove if you want auto-reset on disconnect.
    }

    // ── Message routing ───────────────────────────────────────────────────────

    /**
     * Send a message to all online members of the player's clan.
     * Called from:
     *   1. The ALLOW_CHAT_MESSAGE event (when toggle is ON, intercept normal chat).
     *   2. /clan chat <mensaje> command (explicit one-off send).
     *
     * @param sender  the player sending the message
     * @param message the raw message text
     */
    public static void sendClanMessage(ServerPlayerEntity sender, String message) {
        Optional<Clan> clanOpt = ClanStorage.getClanForPlayer(sender.getUuid());
        if (clanOpt.isEmpty()) {
            sender.sendMessage(Text.literal(TextUtil.colorize(
                CobbleClans.config.getPrefix() + "&cNo perteneces a ningún clan.")));
            return;
        }

        Clan clan = clanOpt.get();
        Optional<ClanMember> memberOpt = clan.getMember(sender.getUuid());
        String rankColor  = memberOpt.map(m -> m.getRank().getColor()).orElse("&7");
        String rankName   = memberOpt.map(m -> m.getRank().getDisplayName()).orElse("?");
        String playerName = sender.getName().getString();

        String formatted = TextUtil.colorize(
            "&8[&6" + clan.getTag() + "&8] "
            + rankColor + rankName + " &8▸ "
            + "&f" + playerName
            + "&7: &e" + message);

        int delivered = 0;
        for (ClanMember member : clan.getMembers()) {
            ServerPlayerEntity online = CobbleClans.server.getPlayerManager()
                .getPlayer(member.getUuid());
            if (online != null) {
                online.sendMessage(Text.literal(formatted));
                delivered++;
            }
        }

        // Spy: log to console and optionally to admin channel
        ClansLogger.clanChat(playerName, clan.getName(), message, delivered);
    }

    /**
     * Returns true if the message was intercepted (clan chat was active).
     * Called from the ALLOW_CHAT_MESSAGE event hook in CobbleClans.java.
     */
    public static boolean intercept(ServerPlayerEntity sender, String message) {
        if (!isToggled(sender.getUuid())) return false;

        // Verify the player is still in a clan (they may have left)
        if (ClanStorage.getClanForPlayer(sender.getUuid()).isEmpty()) {
            // Auto-disable toggle if they left the clan
            toggled.remove(sender.getUuid());
            sender.sendMessage(Text.literal(TextUtil.colorize(
                CobbleClans.config.getPrefix()
                + "&cNo estás en un clan. Chat de clan desactivado.")));
            return false; // Let message go to public chat
        }

        sendClanMessage(sender, message);
        return true; // Message consumed — don't send to public chat
    }
}
