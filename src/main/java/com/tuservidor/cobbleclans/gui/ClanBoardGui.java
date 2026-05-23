package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.model.BoardMessage;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.model.ClanRank;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ClanBoardGui extends BaseGui {

    private final Clan     clan;
    private final ClanRank viewerRank;

    public ClanBoardGui(ServerPlayerEntity player, Clan clan) {
        super(player, 6, "&8&l» &e&lTablón &8| &7" + clan.getName());
        this.clan       = clan;
        this.viewerRank = clan.getMember(player.getUuid())
            .map(ClanMember::getRank).orElse(ClanRank.RECLUTA);
    }

    @Override
    protected void build() {
        fillBorder(GuiItem.filler());

        // Clean expired
        clan.getBoard().removeIf(BoardMessage::isExpired);

        // Sort: PINNED first, then by createdAt desc
        List<BoardMessage> sorted = clan.getBoard().stream()
            .sorted(Comparator.<BoardMessage>comparingInt(m -> m.isPinned() ? 0 : 1)
                .thenComparing(Comparator.comparingLong(BoardMessage::getCreatedAt).reversed()))
            .collect(Collectors.toList());

        int[] displaySlots = { 10,11,12,13,14,15,16,
                                19,20,21,22,23,24,25,
                                28,29,30,31,32,33,34,
                                37,38,39,40,41,42,43 };

        for (int i = 0; i < Math.min(sorted.size(), displaySlots.length); i++) {
            BoardMessage msg = sorted.get(i);
            var icon = GuiItem.of(
                msg.isPinned() ? Items.GOLD_INGOT : Items.PAPER,
                msg.typeColor() + (msg.isPinned() ? "&l📌 " : "") + msg.getType().name(),
                "&f" + wrap(msg.getContent(), 40),
                " ",
                "&8Autor: &7" + msg.getAuthorName(),
                "&8Fecha: &7" + formatDate(msg.getCreatedAt()),
                msg.isPinned() ? "&6Fijado" : "&8Expira: " + formatDate(msg.getExpiresAt()),
                " ",
                viewerRank.canPinBoard() ? "&e» Click: Fijar/Desfijar" : "",
                viewerRank.canEditBoard() ? "&c» Shift+Click: Eliminar" : "");

            setItem(displaySlots[i], icon, () -> handleClick(msg));
        }

        // ── Buttons ───────────────────────────────────────────────────────────
        if (viewerRank.canEditBoard()) {
            setItem(47, GuiItem.of(GuiItem.ADD,
                "&a&lNuevo Mensaje",
                "&7Escribe un mensaje en el chat",
                "&7después de cerrar esta GUI",
                "&8» Click para activar modo escritura"),
                () -> {
                    player.closeHandledScreen();
                    player.sendMessage(Text.literal(TextUtil.colorize(
                        "&e&l[Tablón] &7Escribe tu mensaje en el chat. Prefija con &b/clan board ")));
                });
        }

        setItem(49, GuiItem.of(GuiItem.BACK, "&7&l← Volver",
            "&7Volver al menú principal"),
            () -> new ClanMainGui(player, clan).open());
    }

    private void handleClick(BoardMessage msg) {
        if (viewerRank.canPinBoard()) {
            msg.setPinned(!msg.isPinned());
            if (msg.isPinned()) {
                msg.setPriority(BoardMessage.Priority.PINNED);
                msg.setExpiresAt(0);
            }
            ClanStorage.save(clan);
            new ClanBoardGui(player, clan).open();
        }
    }

    private String formatDate(long ts) {
        if (ts == 0) return "Nunca";
        return java.time.Instant.ofEpochMilli(ts)
            .atZone(java.time.ZoneOffset.UTC).toLocalDate().toString();
    }

    private String wrap(String s, int max) {
        return s.length() > max ? s.substring(0, max - 3) + "..." : s;
    }
}
