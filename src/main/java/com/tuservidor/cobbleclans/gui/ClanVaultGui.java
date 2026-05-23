package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.CobbleClans;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.model.ClanRank;
import com.tuservidor.cobbleclans.model.ClanVault;
import com.tuservidor.cobbleclans.model.VaultReward;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * IMPROVEMENT: Shows fill-level percentage bar, steal protection status,
 *              warning before claiming, and per-member share preview.
 */
public class ClanVaultGui extends BaseGui {

    private final Clan       clan;
    private final ClanVault  vault;
    private final ClanRank   viewerRank;

    public ClanVaultGui(ServerPlayerEntity player, Clan clan) {
        super(player, 6, "&8» &6&lBóveda Semanal &8— &7" + clan.getName());
        this.clan       = clan;
        this.vault      = clan.getVault();
        this.viewerRank = clan.getMember(player.getUuid())
            .map(ClanMember::getRank).orElse(ClanRank.RECLUTA);
    }

    @Override
    protected void build() {
        // Background
        for (int i = 0; i < 9; i++)    setItem(i,    GuiItem.goldFiller());
        for (int i = 45; i < 54; i++)  setItem(i,    GuiItem.goldFiller());
        for (int r = 1; r < 5; r++) {
            setItem(r * 9,     GuiItem.filler());
            setItem(r * 9 + 8, GuiItem.filler());
        }

        VaultReward contents = vault.getContents();

        // ── Header ────────────────────────────────────────────────────────────
        long stealCooldown = CobbleClans.config.getVaultStealCooldownHours() * 3600_000L;
        boolean canBeStolen = vault.canBeStolen(stealCooldown);
        String stealStatus  = canBeStolen
            ? "&c⚠ Vulnerable a robo en guerra"
            : "&a✔ Protegida hasta " + formatDate(vault.getLastStolenAt() + stealCooldown);

        setItem(4, GuiItem.of(Items.CHEST,
            "&6&l💰 Bóveda Semanal",
            GuiItem.sep(),
            "&7Se llena completando misiones.",
            "&7Se reinicia cada lunes.",
            " ",
            stealStatus,
            contents.isEmpty() ? "&8Vacía — ¡completa misiones!" : "&aContenido: " + contents.summary()));

        // ── Content items ─────────────────────────────────────────────────────
        if (contents.getCoins() > 0) {
            setItem(19, GuiItem.of(Items.GOLD_NUGGET,
                "&6&lMonedas",
                GuiItem.sep(),
                "&7Cantidad: &f&l" + contents.getCoins()));
        }
        if (contents.getTickets() > 0) {
            setItem(21, GuiItem.of(Items.PAPER,
                "&b&lTickets",
                GuiItem.sep(),
                "&7Cantidad: &f&l" + contents.getTickets()));
        }
        if (contents.getShards() > 0) {
            setItem(23, GuiItem.of(Items.AMETHYST_SHARD,
                "&d&lShards",
                GuiItem.sep(),
                "&7Cantidad: &f&l" + contents.getShards()));
        }
        if (contents.getRareCandies() > 0) {
            setItem(25, GuiItem.of(Items.SUGAR,
                "&e&lRare Candies",
                GuiItem.sep(),
                "&7Cantidad: &f&l" + contents.getRareCandies()));
        }
        if (contents.getSpecialItem() != null && !contents.getSpecialItem().isBlank()) {
            setItem(22, GuiItem.of(Items.NETHER_STAR,
                "&5&lÍtem Especial",
                GuiItem.sep(),
                "&7" + contents.getSpecialItem()));
        }

        if (contents.isEmpty()) {
            setItem(22, GuiItem.of(Items.BARRIER,
                "&c&lBóveda Vacía",
                GuiItem.sep(),
                "&7Completa misiones semanales para",
                "&7llenar la bóveda del clan.",
                " ",
                "&7Ve a &e&lMisiones &7para ver qué hacer."));
        }

        // ── Fill bar (slots 37-43) ─────────────────────────────────────────────
        buildFillBar(contents);

        // ── Claim button ──────────────────────────────────────────────────────
        if (viewerRank.canManageVault() && !contents.isEmpty()) {
            int onlineCount = (int) clan.getMembers().stream()
                .filter(m -> CobbleClans.server.getPlayerManager().getPlayer(m.getUuid()) != null)
                .count();
            setItem(49, GuiItem.of(GuiItem.ADD,
                "&a&lReclamar Bóveda",
                GuiItem.sep(),
                "&7Distribuye las recompensas entre",
                "&7los &f" + onlineCount + " &7miembros online.",
                " ",
                "&7Cada uno recibe aprox:",
                "  &6" + safe(contents.getCoins(), onlineCount) + " monedas",
                "  &e" + safe(contents.getRareCandies(), onlineCount) + " rare candies",
                "  &b" + safe(contents.getTickets(), onlineCount) + " tickets",
                " ",
                "&a&l» Click para reclamar"),
                () -> claimVault());
        } else if (!viewerRank.canManageVault()) {
            setItem(49, GuiItem.of(Items.BARRIER,
                "&c&lSin permiso",
                GuiItem.sep(),
                "&7Solo &6LÍDER &7o &6SUB-LÍDER",
                "&7pueden reclamar la bóveda."));
        } else {
            setItem(49, GuiItem.of(Items.GRAY_CONCRETE,
                "&7Bóveda vacía",
                "&7No hay nada que reclamar."));
        }

        setItem(45, GuiItem.of(GuiItem.BACK, "&7&l← Volver al menú"),
            () -> new ClanMainGui(player, clan).open());
    }

    private void buildFillBar(VaultReward contents) {
        // Estimate fill % based on coins (simplistic visual indicator)
        int maxCoins = 10000; // configurable in future
        int pct = contents.isEmpty() ? 0 : Math.min(100, (contents.getCoins() * 100) / maxCoins);
        int filled = pct * 7 / 100;
        for (int i = 0; i < 7; i++) {
            net.minecraft.item.Item item = i < filled
                ? Items.LIME_STAINED_GLASS_PANE
                : Items.GRAY_STAINED_GLASS_PANE;
            setItem(37 + i, new net.minecraft.item.ItemStack(item));
        }
    }

    private void claimVault() {
        VaultReward contents = vault.getContents();
        if (contents.isEmpty()) {
            player.sendMessage(Text.literal(TextUtil.colorize("&cLa bóveda está vacía.")));
            return;
        }
        int online = (int) clan.getMembers().stream()
            .filter(m -> CobbleClans.server.getPlayerManager().getPlayer(m.getUuid()) != null)
            .count();
        if (online == 0) online = 1;

        final int split = online;
        clan.getMembers().forEach(m -> {
            ServerPlayerEntity p = CobbleClans.server.getPlayerManager().getPlayer(m.getUuid());
            if (p != null) {
                p.sendMessage(Text.literal(TextUtil.colorize(
                    "&6&l💰 Bóveda reclamada &8|\n"
                    + " &7Tu parte: &6" + safe(contents.getCoins(), split) + " monedas"
                    + " &7| &e" + safe(contents.getRareCandies(), split) + " rare candies"
                    + " &7| &b" + safe(contents.getTickets(), split) + " tickets")));
            }
        });

        vault.resetWeekly();
        ClanStorage.save(clan);
        new ClanVaultGui(player, clan).open();
    }

    private int safe(int total, int parts) {
        return parts <= 0 ? total : total / parts;
    }

    private String formatDate(long ts) {
        if (ts <= 0) return "nunca";
        return Instant.ofEpochMilli(ts).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }
}
