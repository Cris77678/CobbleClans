package com.tuservidor.cobbleclans.gui.admin;

import com.tuservidor.cobbleclans.data.MissionStorage;
import com.tuservidor.cobbleclans.gui.BaseGui;
import com.tuservidor.cobbleclans.gui.GuiItem;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.mission.MissionType;
import com.tuservidor.cobbleclans.model.ClanMission;
import com.tuservidor.cobbleclans.model.VaultReward;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

public class AdminMissionsGui extends BaseGui {

    private final int page;

    public AdminMissionsGui(ServerPlayerEntity player) {
        this(player, 0);
    }

    public AdminMissionsGui(ServerPlayerEntity player, int page) {
        super(player, 6, "&8&l» &c[ADMIN] &a&lMisiones");
        this.page = page;
    }

    @Override
    protected void build() {
        fillBorder(GuiItem.filler());

        List<ClanMission> all = MissionStorage.getAll();
        int[] slots = { 10,11,12,13,14,15,16,
                         19,20,21,22,23,24,25,
                         28,29,30,31,32,33,34 };
        int start = page * slots.length;
        int end   = Math.min(start + slots.length, all.size());

        for (int i = start; i < end; i++) {
            ClanMission m = all.get(i);
            setItem(slots[i - start], buildMissionItem(m),
                () -> openMissionActions(m));
        }

        // ── Header ────────────────────────────────────────────────────────────
        setItem(4, GuiItem.of(GuiItem.MISSION_ICON,
            "&a&lMisiones (" + all.size() + " total)",
            "&7Click en una misión para opciones",
            "&7Activas: &a" + all.stream().filter(ClanMission::isActive).count(),
            "&7Inactivas: &c" + all.stream().filter(m -> !m.isActive()).count()));

        // ── Create new mission ────────────────────────────────────────────────
        setItem(47, GuiItem.of(GuiItem.ADD,
            "&a&lCrear Nueva Misión",
            "&7Usa: /clanadmin mission create",
            "&8» Click para instrucciones"),
            () -> {
                player.closeHandledScreen();
                player.sendMessage(Text.literal(TextUtil.colorize(
                    "&a&l[Admin] &7Comando: &f/clanadmin mission create <tipo> <objetivo> <recompensaCoins>")));
            });

        // ── Pagination ────────────────────────────────────────────────────────
        if (page > 0)
            setItem(45, GuiItem.of(GuiItem.BACK, "&7← Anterior"),
                () -> new AdminMissionsGui(player, page - 1).open());
        if (end < all.size())
            setItem(53, GuiItem.of(Items.ARROW, "&7Siguiente →"),
                () -> new AdminMissionsGui(player, page + 1).open());

        setItem(49, GuiItem.of(GuiItem.BACK, "&7← Volver"),
            () -> new AdminMainGui(player).open());
    }

    private net.minecraft.item.ItemStack buildMissionItem(ClanMission m) {
        return GuiItem.of(
            m.isActive() ? GuiItem.MISSION_ICON : Items.GUNPOWDER,
            (m.isActive() ? "&a" : "&c") + m.getTitle(),
            "&7Tipo: " + m.getType().formatted(),
            "&7Dificultad: " + m.difficultyColor() + m.getDifficulty().name(),
            "&7Objetivo: &f" + m.getTargetValue(),
            "&7Filtro: &f" + (m.getFilter() == null || m.getFilter().isBlank() ? "Ninguno" : m.getFilter()),
            "&7Estado: " + (m.isActive() ? "&aACTIVA" : "&cINACTIVA"),
            "&7Completada por: &f" + m.getCompletedBy().size() + " clanes",
            " ",
            "&e» Click: Toggle activo/inactivo",
            "&c» Shift: Eliminar");
    }

    private void openMissionActions(ClanMission m) {
        // Toggle active
        m.setActive(!m.isActive());
        MissionStorage.save();
        ClansLogger.adminAction(player.getName().getString(),
            "TOGGLE_MISSION " + m.getTitle() + " -> " + m.isActive());
        player.sendMessage(Text.literal(TextUtil.colorize(
            "&a[Admin] Misión '" + m.getTitle() + "' ahora: "
            + (m.isActive() ? "&aACTIVA" : "&cINACTIVA"))));
        new AdminMissionsGui(player, page).open();
    }
}
