package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.model.ClanRank;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class MemberActionGui extends BaseGui {

    private final Clan       clan;
    private final ClanMember target;
    private final ClanRank   viewerRank;

    public MemberActionGui(ServerPlayerEntity player, Clan clan, ClanMember target) {
        super(player, 3, "&8&l» &7Gestionar: &f" + target.getName());
        this.clan       = clan;
        this.target     = target;
        this.viewerRank = clan.getMember(player.getUuid())
            .map(ClanMember::getRank).orElse(ClanRank.RECLUTA);
    }

    @Override
    protected void build() {
        fill(GuiItem.filler());

        // Target info
        setItem(4, GuiItem.of(Items.PLAYER_HEAD,
            target.getRank().getColor() + "&l" + target.getName(),
            "&7Rango actual: " + target.getRank().formatted(),
            "&7Contribución: &f" + target.getContribution() + " pts"));

        // Promote
        if (viewerRank.canManageRanks() && canPromote()) {
            ClanRank nextRank = nextRank(target.getRank(), true);
            setItem(2, GuiItem.of(Items.EMERALD,
                "&a&lAscender",
                "&7Nuevo rango: " + (nextRank != null ? nextRank.formatted() : "&8---"),
                "&8» Click para ascender"),
                () -> {
                    if (nextRank == null) return;
                    target.setRank(nextRank);
                    ClanStorage.save(clan);
                    ClansLogger.rankChanged(target.getName(), nextRank.name(),
                        player.getName().getString(), clan.getName());
                    player.sendMessage(Text.literal(TextUtil.colorize(
                        "&a" + target.getName() + " ascendido a " + nextRank.formatted())));
                    new ClanMembersGui(player, clan).open();
                });
        }

        // Demote
        if (viewerRank.canManageRanks() && canDemote()) {
            ClanRank prevRank = nextRank(target.getRank(), false);
            setItem(6, GuiItem.of(Items.REDSTONE,
                "&c&lDescender",
                "&7Nuevo rango: " + (prevRank != null ? prevRank.formatted() : "&8---"),
                "&8» Click para descender"),
                () -> {
                    if (prevRank == null) return;
                    target.setRank(prevRank);
                    ClanStorage.save(clan);
                    ClansLogger.rankChanged(target.getName(), prevRank.name(),
                        player.getName().getString(), clan.getName());
                    player.sendMessage(Text.literal(TextUtil.colorize(
                        "&c" + target.getName() + " descendido a " + prevRank.formatted())));
                    new ClanMembersGui(player, clan).open();
                });
        }

        // Kick
        if (viewerRank.canKick()) {
            setItem(8, GuiItem.of(GuiItem.CLOSE,
                "&c&lExpulsar",
                "&7Expulsar a " + target.getName() + " del clan",
                "&8» Click para expulsar"),
                () -> {
                    clan.removeMember(target.getUuid());
                    ClanStorage.unbindPlayer(target.getUuid());
                    ClanStorage.save(clan);
                    ClansLogger.memberKicked(target.getName(),
                        player.getName().getString(), clan.getName());

                    ServerPlayerEntity kicked = com.tuservidor.cobbleclans.CobbleClans.server
                        .getPlayerManager().getPlayer(target.getUuid());
                    if (kicked != null) kicked.sendMessage(Text.literal(TextUtil.colorize(
                        "&c¡Fuiste expulsado del clan &6" + clan.getName() + "&c!")));

                    player.sendMessage(Text.literal(TextUtil.colorize(
                        "&c" + target.getName() + " fue expulsado del clan.")));
                    new ClanMembersGui(player, clan).open();
                });
        }

        // Back
        setItem(0, GuiItem.of(GuiItem.BACK, "&7&l← Volver"),
            () -> new ClanMembersGui(player, clan).open());
    }

    private boolean canPromote() {
        ClanRank nr = nextRank(target.getRank(), true);
        return nr != null && viewerRank.outranks(nr);
    }

    private boolean canDemote() {
        return nextRank(target.getRank(), false) != null;
    }

    private ClanRank nextRank(ClanRank current, boolean up) {
        ClanRank[] vals = ClanRank.values();
        for (int i = 0; i < vals.length; i++) {
            if (vals[i] == current) {
                if (up   && i > 0)            return vals[i - 1];
                if (!up  && i < vals.length-1) return vals[i + 1];
            }
        }
        return null;
    }
}
