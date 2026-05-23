package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.model.Clan;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

public class CeremonyGui extends BaseGui {

    private final List<Clan> topClans;
    private final String     seasonName;

    public CeremonyGui(ServerPlayerEntity player, List<Clan> topClans, String seasonName) {
        super(player, 6, "&6&l🏆 Ceremonia — " + seasonName);
        this.topClans   = topClans;
        this.seasonName = seasonName;
    }

    @Override
    protected void build() {
        // Gold border for ceremony
        for (int i = 0; i < 9; i++)    setItem(i,    GuiItem.goldFiller());
        for (int i = 45; i < 54; i++)  setItem(i,    GuiItem.goldFiller());
        for (int r = 1; r < 5; r++) {
            setItem(r * 9,     GuiItem.filler());
            setItem(r * 9 + 8, GuiItem.filler());
        }

        // Title
        setItem(4, GuiItem.of(GuiItem.TROPHY,
            "&6&l🏆 FIN DE TEMPORADA — " + seasonName,
            GuiItem.sep(),
            "&7¡Gracias a todos los participantes!",
            "&7Una nueva temporada comenzará pronto.",
            " ",
            "&7Clanes que compitieron: &f" + topClans.size()));

        // ── Podium ────────────────────────────────────────────────────────────
        if (!topClans.isEmpty()) podiumSlot(topClans.get(0), 1, 11, Items.GOLD_BLOCK,
            "&6&l🥇 CAMPEÓN DE TEMPORADA", "&6Recompensas: Título + Shiny + Tag dorado");
        if (topClans.size() > 1) podiumSlot(topClans.get(1), 2, 13, Items.IRON_BLOCK,
            "&7&l🥈 SEGUNDO LUGAR", "&7Recompensas: Título + Rare candies ×50");
        if (topClans.size() > 2) podiumSlot(topClans.get(2), 3, 15, Items.COPPER_BLOCK,
            "&c&l🥉 TERCER LUGAR", "&cRecompensas: Título + Rare candies ×25");

        // ── Top 4-10 ─────────────────────────────────────────────────────────
        int[] slots = { 28,29,30,31,32,33,34 };
        for (int i = 3; i < Math.min(topClans.size(), 10); i++) {
            Clan c = topClans.get(i);
            setItem(slots[i - 3], GuiItem.of(Items.PAPER,
                "&7#" + (i + 1) + " &f" + c.getName() + " &8[" + c.getTag() + "]",
                "&7Score: &6" + c.getStats().getRankingScore(c.getLevel()),
                "&7Guerras: &a" + c.getStats().getWarsWon(),
                "&8Recompensas: Badge de temporada"));
        }

        // ── Claim ─────────────────────────────────────────────────────────────
        setItem(49, GuiItem.of(Items.EMERALD,
            "&a&lReclamar Recompensas de Participación",
            GuiItem.sep(),
            "&7Todos los participantes reciben:",
            "&7• Badge de temporada",
            "&7• Rare candies ×10",
            "&7• XP de clan",
            " ",
            "&a&l» Click para reclamar"),
            () -> {
                player.sendMessage(Text.literal(
                    com.tuservidor.cobbleclans.util.TextUtil.colorize(
                        "&a&l[Ceremonia] &7¡Recompensas de participación aplicadas!")));
                player.closeHandledScreen();
            });

        setItem(53, GuiItem.of(GuiItem.CLOSE, "&c&lCerrar"),
            player::closeHandledScreen);
    }

    private void podiumSlot(Clan c, int pos, int slot,
                             net.minecraft.item.Item item, String title, String reward) {
        setItem(slot, GuiItem.of(item, title,
            GuiItem.sep(),
            "&f&l" + c.getName() + " &8[" + c.getTag() + "]",
            "&7Score: &6&l" + c.getStats().getRankingScore(c.getLevel()),
            "&7Guerras: &a" + c.getStats().getWarsWon()
                + " &8/ &cPerdidas: " + c.getStats().getWarsLost(),
            "&7Pokémon wins: &b" + c.getStats().getPokemonWins(),
            "&7Misiones: &a" + c.getStats().getMissionsDone(),
            " ",
            reward));
    }
}
