package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanStats;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public class ClanStatsGui extends BaseGui {

    private final Clan clan;

    public ClanStatsGui(ServerPlayerEntity player, Clan clan) {
        super(player, 5, "&8&l» &7&lEstadísticas &8| &7" + clan.getName());
        this.clan = clan;
    }

    @Override
    protected void build() {
        fillBorder(GuiItem.filler());
        ClanStats s = clan.getStats();

        setItem(10, GuiItem.of(net.minecraft.item.Items.IRON_SWORD,
            "&c&lGuerras",
            "&7Ganadas: &a" + s.getWarsWon(),
            "&7Perdidas: &c" + s.getWarsLost(),
            "&7Defensas ganadas: &a" + s.getDefenseWins(),
            "&7Ratio: &f" + ratio(s.getWarsWon(), s.getWarsLost()),
            " ",
            "&7Score de guerra: &6" + (s.getWarsWon() * 3 + s.getDefenseWins() * 2)));

        setItem(12, GuiItem.of(net.minecraft.item.Items.LIME_DYE,
            "&b&lCombates Pokémon",
            "&7Victorias: &a" + s.getPokemonWins(),
            "&7Derrotas: &c" + s.getPokemonLosses(),
            "&7Ratio: &f" + ratio(s.getPokemonWins(), s.getPokemonLosses())));

        setItem(14, GuiItem.of(net.minecraft.item.Items.NETHER_STAR,
            "&e&lMisiones",
            "&7Completadas: &a" + s.getMissionsDone(),
            "&7Contribución total: &f" + s.getTotalContribution() + " pts"));

        setItem(16, GuiItem.of(net.minecraft.item.Items.EXPERIENCE_BOTTLE,
            "&a&lNivel y XP",
            "&7Nivel: &e" + clan.getLevel(),
            "&7XP total: &f" + clan.getExperience(),
            "&7XP próximo nivel: &7" + (1000 - clan.getExperience() % 1000),
            TextUtil.progressBar((int)(clan.getExperience() % 1000), 1000, 20, "&a", "&8")));

        int score = s.getRankingScore(clan.getLevel());
        setItem(22, GuiItem.of(net.minecraft.item.Items.GOLD_INGOT,
            "&6&lPuntuación de Temporada",
            "&7Score total: &6&l" + score,
            " ",
            "&7Guerras×3:   &f" + (s.getWarsWon() * 3),
            "&7Pokémon×2:   &f" + (s.getPokemonWins() * 2),
            "&7Misiones:    &f" + s.getMissionsDone(),
            "&7Defensas×2:  &f" + (s.getDefenseWins() * 2),
            "&7Nivel:       &f" + clan.getLevel(),
            " ",
            "&7Ranking actual: &e#" + clan.getRanking()));

        setItem(40, GuiItem.of(GuiItem.BACK, "&7&l← Volver"),
            () -> new ClanMainGui(player, clan).open());
    }

    private String ratio(int wins, int losses) {
        if (losses == 0) return wins + ":0 (perfecto)";
        return String.format("%.2f", (double) wins / losses);
    }
}
