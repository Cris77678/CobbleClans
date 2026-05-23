package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.model.ClanRank;
import com.tuservidor.cobbleclans.model.WarRecord;
import com.tuservidor.cobbleclans.war.WarManager;
import com.tuservidor.cobbleclans.war.WarSession;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

public class ClanWarsGui extends BaseGui {

    private final Clan     clan;
    private final ClanRank viewerRank;

    public ClanWarsGui(ServerPlayerEntity player, Clan clan) {
        super(player, 6, "&8» &c&l⚔ Guerras &8— &7" + clan.getName());
        this.clan       = clan;
        this.viewerRank = clan.getMember(player.getUuid())
            .map(ClanMember::getRank).orElse(ClanRank.RECLUTA);
    }

    @Override
    protected void build() {
        for (int i = 0; i < 9; i++)    setItem(i, GuiItem.darkFiller());
        for (int i = 45; i < 54; i++)  setItem(i, GuiItem.darkFiller());
        for (int r = 1; r < 5; r++) {
            setItem(r * 9,     GuiItem.filler());
            setItem(r * 9 + 8, GuiItem.filler());
        }

        // ── Active war status ─────────────────────────────────────────────────
        UUID warId = WarManager.getWarForClan(clan.getId());
        if (warId != null) {
            WarSession session = WarManager.getSession(warId);
            if (session != null) {
                String opp    = session.getOpponentClanName(clan.getId());
                boolean teamA = session.getClanAId().equals(clan.getId());
                int myWins    = teamA ? session.getPokemonWinsA() : session.getPokemonWinsB();
                int oppWins   = teamA ? session.getPokemonWinsB() : session.getPokemonWinsA();
                int myPvp     = teamA ? session.getPvpScoreA()    : session.getPvpScoreB();
                int oppPvp    = teamA ? session.getPvpScoreB()    : session.getPvpScoreA();

                setItem(4, GuiItem.of(Items.IRON_SWORD,
                    "&c&l⚔ GUERRA ACTIVA vs " + opp,
                    GuiItem.sep(),
                    "&7Fase: &e" + session.getPhase().name(),
                    "&7Tiempo en fase: &f" + (session.phaseElapsedMs() / 1000) + "s",
                    " ",
                    "&7PvP: &a" + myPvp + " &8vs &c" + oppPvp,
                    "&7Pokémon: &a" + myWins + " &8vs &c" + oppWins,
                    "&7Arena: &b" + (session.getArena() != null ? session.getArena().getName() : "—"),
                    " ",
                    session.getPhase().name().equals("CHALLENGED")
                        ? "&eUsa /clan waraccept o /clan wardecline" : ""));
            }
        } else {
            setItem(4, GuiItem.of(Items.WHITE_WOOL,
                "&7Sin guerra activa",
                GuiItem.sep(),
                "&7Tu clan no está en guerra ahora.",
                " ",
                viewerRank.canDeclareWar()
                    ? "&7Usa &f/clan war <clan> &7para desafiar"
                    : "&8Requiere rango &6SUBLÍDER+",
                " ",
                clan.isOnWarCooldown()
                    ? "&c⏳ Cooldown activo: " + cooldownLeft()
                    : "&aListo para declarar guerra"));
        }

        // ── War stats ─────────────────────────────────────────────────────────
        setItem(22, GuiItem.of(Items.BOOK,
            "&e&lEstadísticas de Guerra",
            GuiItem.sep(),
            "&7Ganadas:  &a" + clan.getStats().getWarsWon(),
            "&7Perdidas: &c" + clan.getStats().getWarsLost(),
            "&7Ratio: &f" + warRatio(),
            "&7Pokémon wins: &b" + clan.getStats().getPokemonWins(),
            "&7Defensas ganadas: &a" + clan.getStats().getDefenseWins(),
            " ",
            "&7Score de guerra: &6"
                + (clan.getStats().getWarsWon() * 3 + clan.getStats().getDefenseWins() * 2)));

        // ── History ───────────────────────────────────────────────────────────
        List<WarRecord> history = clan.getWarHistory();
        int[] slots = { 28,29,30,31,32,33,34,37,38,39,40,41,42,43 };
        for (int i = 0; i < Math.min(history.size(), slots.length); i++) {
            WarRecord rec = history.get(i);
            setItem(slots[i], GuiItem.of(
                rec.isWon() ? Items.DIAMOND_SWORD : Items.WOODEN_SWORD,
                (rec.isWon() ? "&a&l✔ Victoria" : "&c&l✖ Derrota")
                    + " &8vs &7" + rec.getOpponentClanName(),
                "&7Arena: &f" + rec.getArenaName(),
                "&7PvP Score: &f" + rec.getPvpScore(),
                "&7Pokémon wins: &f" + rec.getPokemonWins(),
                "&8" + formatDate(rec.getTimestamp())));
        }

        if (history.isEmpty()) {
            setItem(35, GuiItem.of(Items.BARRIER,
                "&8Sin historial de guerras",
                GuiItem.sep(),
                "&7¡Desafía a otros clanes para",
                "&7ver tu historial aquí!"));
        }

        setItem(49, GuiItem.of(GuiItem.BACK, "&7&l← Volver al menú"),
            () -> new ClanMainGui(player, clan).open());
    }

    private String warRatio() {
        int w = clan.getStats().getWarsWon(), l = clan.getStats().getWarsLost();
        if (l == 0) return w + ":0";
        return String.format("%.2f", (double) w / l);
    }

    private String cooldownLeft() {
        long ms = clan.getWarCooldownUntil() - System.currentTimeMillis();
        if (ms <= 0) return "0s";
        return com.tuservidor.cobbleclans.util.TextUtil.formatSeconds(ms / 1000);
    }

    private String formatDate(long ts) {
        return Instant.ofEpochMilli(ts).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }
}
