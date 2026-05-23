package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;
import java.util.Optional;

/**
 * IMPROVEMENT: Richer podium display with medal emojis, position badges,
 *              my-clan highlighted in green wherever it appears in the list.
 *              Shows season end countdown if configured.
 */
public class ClanRankingsGui extends BaseGui {

    public ClanRankingsGui(ServerPlayerEntity player) {
        super(player, 6, "&8» &6&l🏆 Rankings &8— &7" + CobbleClans.config.getSeasonName());
    }

    @Override
    protected void build() {
        // Dark border
        for (int i = 0; i < 9; i++)    setItem(i,    GuiItem.darkFiller());
        for (int i = 45; i < 54; i++)  setItem(i,    GuiItem.darkFiller());
        for (int r = 1; r < 5; r++) {
            setItem(r * 9,     GuiItem.filler());
            setItem(r * 9 + 8, GuiItem.filler());
        }

        List<Clan> top    = ClanStorage.getLeaderboard(21);
        Optional<Clan> me = ClanStorage.getClanForPlayer(player.getUuid());

        // ── Header info ───────────────────────────────────────────────────────
        long endTs = CobbleClans.config.getSeasonEndTimestamp();
        String endStr = endTs > 0
            ? "&7Termina en: &e" + TextUtil.formatSeconds((endTs - System.currentTimeMillis()) / 1000)
            : "&7Sin fecha de fin configurada";

        setItem(4, GuiItem.of(GuiItem.TROPHY,
            "&6&l🏆 " + CobbleClans.config.getSeasonName(),
            GuiItem.sep(),
            endStr,
            "&7Clanes rankeados: &f" + top.size(),
            " ",
            "&7El score se calcula por:",
            "&8  Guerras×3 + Pokémon×2 + Misiones + Nivel"));

        // ── Podium (top 3) ────────────────────────────────────────────────────
        if (!top.isEmpty()) buildPodiumSlot(top.get(0), 1, 10, Items.GOLD_BLOCK,   "&6&l🥇 #1 ", me);
        if (top.size() > 1) buildPodiumSlot(top.get(1), 2, 13, Items.IRON_BLOCK,   "&7&l🥈 #2 ", me);
        if (top.size() > 2) buildPodiumSlot(top.get(2), 3, 16, Items.COPPER_BLOCK, "&c&l🥉 #3 ", me);

        // ── Rest of leaderboard (rows 2-4, slots 19-43) ───────────────────────
        int[] slots = {
            19,20,21,22,23,24,25,
            28,29,30,31,32,33,34,
            37,38,39,40,41,42,43
        };
        for (int i = 3; i < Math.min(top.size(), 3 + slots.length); i++) {
            Clan c = top.get(i);
            boolean isMe = me.isPresent() && me.get().getId().equals(c.getId());
            int pos = i + 1;
            setItem(slots[i - 3], GuiItem.of(
                isMe ? Items.LIME_CONCRETE : Items.GRAY_CONCRETE,
                (isMe ? "&a&l" : "&7&l") + "#" + pos + " &f" + c.getName() + " &8[" + c.getTag() + "]",
                "&7Score: &6" + c.getStats().getRankingScore(c.getLevel()),
                "&7Nivel: &e" + c.getLevel(),
                "&7G&a" + c.getStats().getWarsWon() + " &7/ P&c" + c.getStats().getWarsLost(),
                "&7Pokémon wins: &b" + c.getStats().getPokemonWins(),
                "&7Misiones: &a" + c.getStats().getMissionsDone(),
                isMe ? " \n&a&l◀ Este es tu clan" : ""));
        }

        // ── My clan outside top if not shown ──────────────────────────────────
        me.ifPresent(mc -> {
            boolean shown = top.stream().limit(3 + slots.length)
                .anyMatch(c -> c.getId().equals(mc.getId()));
            if (!shown) {
                int mPos = ClanStorage.getLeaderboard(Integer.MAX_VALUE).indexOf(mc) + 1;
                setItem(49, GuiItem.of(Items.LIME_CONCRETE,
                    "&a&l▶ Tu clan: #" + mPos,
                    GuiItem.sep(),
                    "&f" + mc.getName() + " &8[" + mc.getTag() + "]",
                    "&7Score: &6" + mc.getStats().getRankingScore(mc.getLevel()),
                    "&7Nivel: &e" + mc.getLevel()));
            }
        });

        // ── Close ─────────────────────────────────────────────────────────────
        setItem(53, GuiItem.of(GuiItem.CLOSE, "&c&lCerrar"),
            player::closeHandledScreen);
    }

    private void buildPodiumSlot(Clan c, int pos, int slot,
                                  net.minecraft.item.Item item, String prefix,
                                  Optional<Clan> me) {
        boolean isMe = me.isPresent() && me.get().getId().equals(c.getId());
        setItem(slot, GuiItem.of(item,
            prefix + (isMe ? "&a&l" : "&f") + c.getName() + " &8[" + c.getTag() + "]",
            GuiItem.sep(),
            "&7Score: &6&l" + c.getStats().getRankingScore(c.getLevel()),
            "&7Nivel: &e" + c.getLevel(),
            "&7Guerras ganadas: &a" + c.getStats().getWarsWon(),
            "&7Pokémon wins: &b" + c.getStats().getPokemonWins(),
            "&7Misiones: &a" + c.getStats().getMissionsDone(),
            "&7Miembros: &f" + c.getMembers().size(),
            isMe ? " \n&a&l★ Tu clan" : ""));
    }
}
