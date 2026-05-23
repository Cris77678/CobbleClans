package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.model.ClanRank;
import com.tuservidor.cobbleclans.model.ClanVault;
import com.tuservidor.cobbleclans.util.TextUtil;
import com.tuservidor.cobbleclans.war.WarManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * IMPROVEMENT: Professional clan hub with:
 * - Active war indicator in header
 * - Protection / cooldown warnings
 * - XP bar with color gradient
 * - Cleaner slot layout with decorative separators
 * - Refresh button (re-opens GUI with fresh data)
 */
public class ClanMainGui extends BaseGui {

    private final Clan clan;

    public ClanMainGui(ServerPlayerEntity player, Clan clan) {
        super(player, 6, "&8» &6&lCobbleClans &8◆ &7" + clan.getTag() + " " + clan.getName());
        this.clan = clan;
    }

    @Override
    protected void build() {
        // ── Background ────────────────────────────────────────────────────────
        for (int i = 0; i < 9; i++)       setItem(i,    GuiItem.darkFiller());
        for (int i = 45; i < 54; i++)     setItem(i,    GuiItem.darkFiller());
        for (int r = 1; r < 5; r++) {
            setItem(r * 9,     GuiItem.filler());
            setItem(r * 9 + 8, GuiItem.filler());
        }

        // ── Row 0 — clan header ───────────────────────────────────────────────
        setItem(1,  buildEmblemIcon());
        setItem(4,  buildWarStatusIcon());
        setItem(7,  buildLevelIcon());

        // ── XP Bar (row 1, slots 10-16) ───────────────────────────────────────
        buildXpBar();

        // ── Row 2 — top navigation ────────────────────────────────────────────
        setItem(19, GuiItem.of(GuiItem.MEMBERS,
            "&b&lMiembros &8[" + clan.getMembers().size() + "/" + CobbleClans.config.getMaxClanMembers() + "]",
            GuiItem.sep(),
            "&7Gestiona los miembros del clan.",
            "&7Cambia rangos, expulsa o invita.",
            " ",
            "&e&l» Click para abrir"),
            () -> new ClanMembersGui(player, clan).open());

        setItem(21, GuiItem.of(GuiItem.MISSIONS,
            "&a&lMisiones Semanales",
            GuiItem.sep(),
            "&7Completa misiones para llenar",
            "&7la &6Bóveda Semanal &7del clan.",
            " ",
            "&e&l» Click para abrir"),
            () -> new ClanMissionsGui(player, clan).open());

        setItem(23, GuiItem.of(GuiItem.BOARD,
            "&e&lTablón de Anuncios",
            GuiItem.sep(),
            "&7Mensajes, estrategias y recordatorios",
            "&7del clan. Fija los más importantes.",
            " ",
            "&e&l» Click para abrir"),
            () -> new ClanBoardGui(player, clan).open());

        setItem(25, GuiItem.of(GuiItem.VAULT,
            "&6&lBóveda Semanal",
            GuiItem.sep(),
            "&7Recompensas acumuladas con misiones.",
            "&7Se reinicia cada lunes 00:00 UTC.",
            " ",
            vault().getContents().isEmpty() ? "&8Vacía" : "&a" + vault().getContents().summary(),
            " ",
            "&e&l» Click para abrir"),
            () -> new ClanVaultGui(player, clan).open());

        // ── Row 3 — competition ───────────────────────────────────────────────
        setItem(28, GuiItem.of(GuiItem.WAR,
            "&c&lGuerras",
            GuiItem.sep(),
            "&7Guerras ganadas: &a" + clan.getStats().getWarsWon(),
            "&7Guerras perdidas: &c" + clan.getStats().getWarsLost(),
            " ",
            WarManager.isInWar(clan.getId()) ? "&c&l⚔ ¡EN GUERRA AHORA!" : "&7Sin guerra activa.",
            " ",
            "&e&l» Click para abrir"),
            () -> new ClanWarsGui(player, clan).open());

        setItem(30, GuiItem.of(GuiItem.RANKINGS,
            "&6&lRankings &8— &7" + CobbleClans.config.getSeasonName(),
            GuiItem.sep(),
            "&7Posición actual: &e#" + (clan.getRanking() == 0 ? "?" : clan.getRanking()),
            "&7Score: &6" + clan.getStats().getRankingScore(clan.getLevel()),
            " ",
            "&e&l» Click para ver top clanes"),
            () -> new ClanRankingsGui(player).open());

        setItem(32, GuiItem.of(GuiItem.STATS,
            "&7&lEstadísticas Completas",
            GuiItem.sep(),
            "&7Pokémon wins: &b" + clan.getStats().getPokemonWins(),
            "&7Misiones: &a" + clan.getStats().getMissionsDone(),
            "&7Contribución: &f" + clan.getStats().getTotalContribution(),
            " ",
            "&e&l» Click para abrir"),
            () -> new ClanStatsGui(player, clan).open());

        setItem(34, GuiItem.of(GuiItem.HISTORY,
            "&7&lHistorial de Guerras",
            GuiItem.sep(),
            "&7Últimas &f" + clan.getWarHistory().size() + " &7guerras jugadas.",
            " ",
            "&e&l» Click para abrir"),
            () -> new ClanWarsGui(player, clan).open());

        // ── Row 4 — bottom bar ────────────────────────────────────────────────
        Optional<ClanMember> member = clan.getMember(player.getUuid());
        ClanRank rank = member.map(ClanMember::getRank).orElse(ClanRank.RECLUTA);

        // Refresh
        setItem(46, GuiItem.of(Items.COMPASS,
            "&7&lRefrescar",
            "&7Recarga la información del menú.",
            " ",
            "&e&l» Click para refrescar"),
            () -> {
                // Re-fetch clan from storage in case it changed
                Clan fresh = ClanStorage.get(clan.getId());
                if (fresh != null) new ClanMainGui(player, fresh).open();
                else player.closeHandledScreen();
            });

        // Clan Chat toggle button — visible to all members
        boolean chatOn = com.tuservidor.cobbleclans.chat.ClanChatManager.isToggled(player.getUuid());
        setItem(47, GuiItem.of(
            chatOn ? Items.LIME_CONCRETE : Items.GRAY_CONCRETE,
            chatOn ? "&a&l💬 Chat de Clan: ACTIVADO" : "&7&l💬 Chat de Clan: DESACTIVADO",
            GuiItem.sep(),
            chatOn
                ? "&7Tus mensajes van &asolo a tu clan."
                : "&7Tus mensajes van al &fchat global.",
            " ",
            "&7También: &f/cc &7o &f/clan chat",
            " ",
            "&e» Click para " + (chatOn ? "desactivar" : "activar")),
            () -> {
                boolean nowOn = com.tuservidor.cobbleclans.chat.ClanChatManager.toggle(player.getUuid());
                com.tuservidor.cobbleclans.logging.ClansLogger.clanChatToggle(
                    player.getName().getString(), clan.getName(), nowOn);
                player.sendMessage(Text.literal(TextUtil.colorize(
                    "&8[&6" + clan.getTag() + "&8] "
                    + (nowOn ? "&a&lChat de clan ACTIVADO &7— solo tu clan te verá."
                             : "&c&lChat de clan DESACTIVADO &7— volviendo al global."))));
                // Re-open to reflect the new state
                Clan fresh = ClanStorage.get(clan.getId());
                new ClanMainGui(player, fresh != null ? fresh : clan).open();
            });

        // Settings (leader only) or description
        if (rank.canEditSettings()) {
            setItem(49, GuiItem.of(GuiItem.SETTINGS,
                "&7&lConfiguración del Clan",
                GuiItem.sep(),
                "&7Edita nombre, emblema, descripción.",
                "&7Abre/cierra el clan.",
                " ",
                "&8Solo LÍDER",
                "&e&l» Click para abrir"),
                () -> new ClanSettingsGui(player, clan).open());
        } else {
            setItem(49, GuiItem.of(Items.NAME_TAG,
                "&7&lTu Rango: " + rank.formatted(),
                GuiItem.sep(),
                "&7Clan: &6" + clan.getName(),
                "&7Tag: &f[" + clan.getTag() + "]",
                "&7Miembro desde: &f" + joinDate(member.orElse(null))));
        }

        // Protection/cooldown info
        if (clan.isProtected()) {
            long prot = clan.getNewClanProtectionUntil() - System.currentTimeMillis();
            setItem(52, GuiItem.of(Items.TOTEM_OF_UNDYING,
                "&a&lProtección Activa",
                GuiItem.sep(),
                "&7Tu clan es inmune a guerras.",
                "&7Expira en: &f" + TextUtil.formatSeconds(prot / 1000)));
        } else if (clan.isOnWarCooldown()) {
            long cd = clan.getWarCooldownUntil() - System.currentTimeMillis();
            setItem(52, GuiItem.of(Items.CLOCK,
                "&c&lCooldown de Guerra",
                GuiItem.sep(),
                "&7No puedes declarar guerra todavía.",
                "&7Tiempo restante: &f" + TextUtil.formatSeconds(cd / 1000)));
        }
    }

    // ── Icon builders ─────────────────────────────────────────────────────────

    private ItemStack buildEmblemIcon() {
        Item icon;
        try {
            icon = net.minecraft.registry.Registries.ITEM.get(
                net.minecraft.util.Identifier.of(clan.getEmblem()));
            if (icon == Items.AIR) icon = Items.SHIELD;
        } catch (Exception e) {
            icon = Items.SHIELD;
        }
        return GuiItem.of(icon,
            "&6&l[" + clan.getTag() + "] &f" + clan.getName(),
            GuiItem.sep(),
            "&7Nivel: &e" + clan.getLevel() + " &8| &7Score: &6" + clan.getStats().getRankingScore(clan.getLevel()),
            "&7Fundado: &f" + formatDate(clan.getCreatedAt()),
            "&7Miembros: &f" + clan.getMembers().size() + "&7/&f" + CobbleClans.config.getMaxClanMembers(),
            " ",
            clan.getDescription().isBlank() ? "&8Sin descripción" : "&7" + clan.getDescription());
    }

    private ItemStack buildWarStatusIcon() {
        boolean inWar = WarManager.isInWar(clan.getId());
        if (inWar) {
            var session = WarManager.getSession(WarManager.getWarForClan(clan.getId()));
            String opp  = session != null ? session.getOpponentClanName(clan.getId()) : "?";
            return GuiItem.of(Items.IRON_SWORD,
                "&c&l⚔ ¡EN GUERRA!",
                GuiItem.sep(),
                "&7Rival: &6" + opp,
                "&7Fase: &e" + (session != null ? session.getPhase().name() : "?"),
                " ",
                "&c&lUsa /clan menu para ver detalles.");
        }
        return GuiItem.of(Items.PAPER,
            "&e&lResumen del Clan",
            GuiItem.sep(),
            "&7Guerras G/P: &a" + clan.getStats().getWarsWon() + " &7/ &c" + clan.getStats().getWarsLost(),
            "&7Pokémon wins: &b" + clan.getStats().getPokemonWins(),
            "&7Misiones: &a" + clan.getStats().getMissionsDone(),
            "&7Temporada: &f" + CobbleClans.config.getSeasonName());
    }

    private ItemStack buildLevelIcon() {
        long xpInLevel = clan.getExperience() % 1000;
        int pct = (int)((xpInLevel / 1000.0) * 100);
        return GuiItem.of(Items.EXPERIENCE_BOTTLE,
            "&a&lNivel " + clan.getLevel() + " &8/ &750",
            GuiItem.sep(),
            "&7XP actual: &f" + xpInLevel + "&7/1000",
            "&7Progreso: &a" + pct + "%",
            TextUtil.progressBar((int) xpInLevel, 1000, 18, "&a", "&8"),
            " ",
            "&7XP total: &6" + clan.getExperience());
    }

    private void buildXpBar() {
        long xpInLevel = clan.getExperience() % 1000;
        int  filled    = (int)((xpInLevel / 1000.0) * 7);
        Item[] colors  = {
            Items.GREEN_STAINED_GLASS_PANE,
            Items.LIME_STAINED_GLASS_PANE,
            Items.YELLOW_STAINED_GLASS_PANE,
            Items.ORANGE_STAINED_GLASS_PANE,
        };
        for (int i = 0; i < 7; i++) {
            Item item = i < filled
                ? colors[Math.min(i, colors.length - 1)]
                : Items.GRAY_STAINED_GLASS_PANE;
            setItem(10 + i, new ItemStack(item));
        }
    }

    private ClanVault vault() { return clan.getVault(); }

    private String formatDate(long ts) {
        return Instant.ofEpochMilli(ts).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }

    private String joinDate(ClanMember m) {
        if (m == null) return "?";
        return Instant.ofEpochMilli(m.getJoinedAt()).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }
}
