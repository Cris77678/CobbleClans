package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.model.ClanRank;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;
import java.util.Optional;

public class ClanMembersGui extends BaseGui {

    private static final int PAGE_SIZE = 36; // slots 9-44
    private final Clan clan;
    private final int  page;

    public ClanMembersGui(ServerPlayerEntity player, Clan clan) {
        this(player, clan, 0);
    }

    public ClanMembersGui(ServerPlayerEntity player, Clan clan, int page) {
        super(player, 6, "&8&l» &b&lMiembros &8| &7" + clan.getName());
        this.clan = clan;
        this.page = page;
    }

    @Override
    protected void build() {
        fillBorder(GuiItem.filler());

        List<ClanMember> members = clan.getMembers();
        int start = page * PAGE_SIZE;
        int end   = Math.min(start + PAGE_SIZE, members.size());

        Optional<ClanMember> viewer = clan.getMember(player.getUuid());
        ClanRank viewerRank = viewer.map(ClanMember::getRank).orElse(ClanRank.RECLUTA);

        for (int i = start; i < end; i++) {
            ClanMember member = members.get(i);
            int slot = 9 + (i - start);
            boolean online = CobbleClans.server.getPlayerManager()
                .getPlayer(member.getUuid()) != null;

            var icon = GuiItem.of(Items.PLAYER_HEAD,
                member.getRank().getColor() + "&l" + member.getName(),
                "&7Rango: " + member.getRank().formatted(),
                "&7Estado: " + (online ? "&aOnline" : "&8Offline"),
                "&7Contribución: &f" + member.getContribution() + " pts",
                "&7Ingresó: &f" + formatDate(member.getJoinedAt()),
                " ",
                viewerRank.canKick() && !member.getUuid().equals(player.getUuid())
                    && viewerRank.outranks(member.getRank())
                    ? "&c&l» Click derecho: Expulsar" : "",
                viewerRank.canManageRanks() && !member.getUuid().equals(player.getUuid())
                    && viewerRank.outranks(member.getRank())
                    ? "&e&l» Click izquierdo: Cambiar rango" : "");

            final ClanMember fm = member;
            setItem(slot, icon, () -> handleMemberClick(fm, viewerRank));
        }

        // ── Pagination ────────────────────────────────────────────────────────
        if (page > 0) {
            setItem(45, GuiItem.of(GuiItem.BACK, "&7&l← Anterior"),
                () -> new ClanMembersGui(player, clan, page - 1).open());
        }
        setItem(49, GuiItem.of(GuiItem.BACK, "&7&l← Volver",
            "&7Volver al menú principal"),
            () -> new ClanMainGui(player, clan).open());
        if (end < members.size()) {
            setItem(53, GuiItem.of(Items.ARROW, "&7&lSiguiente →"),
                () -> new ClanMembersGui(player, clan, page + 1).open());
        }

        // ── Member count header ───────────────────────────────────────────────
        setItem(4, GuiItem.of(Items.PLAYER_HEAD,
            "&b&lMiembros del clan",
            "&7Total: &f" + members.size() + "&7/&f" + CobbleClans.config.getMaxClanMembers(),
            "&7Página: &f" + (page + 1)));
    }

    private void handleMemberClick(ClanMember target, ClanRank viewerRank) {
        if (target.getUuid().equals(player.getUuid())) return;
        if (!viewerRank.outranks(target.getRank())) return;
        // Open member action GUI
        new MemberActionGui(player, clan, target).open();
    }

    private String formatDate(long ts) {
        var date = java.time.Instant.ofEpochMilli(ts)
            .atZone(java.time.ZoneOffset.UTC).toLocalDate();
        return date.toString();
    }
}
