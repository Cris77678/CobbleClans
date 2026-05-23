package com.tuservidor.cobbleclans.gui.admin;

import com.tuservidor.cobbleclans.gui.BaseGui;
import com.tuservidor.cobbleclans.gui.GuiItem;
import com.tuservidor.cobbleclans.season.SeasonManager;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

public class AdminMainGui extends BaseGui {

    public AdminMainGui(ServerPlayerEntity player) {
        super(player, 4, "&8&l» &c&l[ADMIN] &7CobbleClans");
    }

    @Override
    protected void build() {
        fill(GuiItem.filler());

        setItem(10, GuiItem.of(GuiItem.MISSION_ICON,
            "&a&lGestión de Misiones",
            "&7Crear, editar y eliminar",
            "&7misiones semanales.",
            "&8» Click para abrir"),
            () -> new AdminMissionsGui(player).open());

        setItem(13, GuiItem.of(GuiItem.ARENA_ICON,
            "&b&lGestión de Arenas",
            "&7Crear y configurar arenas",
            "&7de guerra.",
            "&8» Click para abrir"),
            () -> new AdminArenasGui(player).open());

        setItem(16, GuiItem.of(GuiItem.SEASON,
            "&6&lTemporada",
            "&7Terminar temporada actual",
            "&7y lanzar ceremonia.",
            "&8» Click para terminar temporada"),
            () -> {
                SeasonManager.endSeason(com.tuservidor.cobbleclans.CobbleClans.server);
                player.closeHandledScreen();
            });

        setItem(28, GuiItem.of(Items.COMPARATOR,
            "&7&lRecargar Config",
            "&7Hot-reload de config.json",
            "&8» Click para recargar"),
            () -> {
                com.tuservidor.cobbleclans.CobbleClans.config.reload();
                player.sendMessage(net.minecraft.text.Text.literal(
                    com.tuservidor.cobbleclans.util.TextUtil.colorize(
                        "&a[Admin] Configuración recargada.")));
                new AdminMainGui(player).open();
            });

        setItem(31, GuiItem.of(Items.REDSTONE_TORCH,
            "&c&lReset Semanal Manual",
            "&7Fuerza reset de misiones y bóvedas.",
            "&8» Click para ejecutar"),
            () -> {
                com.tuservidor.cobbleclans.data.MissionStorage.resetAllProgress();
                com.tuservidor.cobbleclans.data.ClanStorage.getAllClans().forEach(c -> {
                    c.getVault().resetWeekly();
                    com.tuservidor.cobbleclans.data.ClanStorage.save(c);
                });
                com.tuservidor.cobbleclans.logging.ClansLogger.adminAction(
                    player.getName().getString(), "MANUAL_WEEKLY_RESET");
                player.sendMessage(net.minecraft.text.Text.literal(
                    com.tuservidor.cobbleclans.util.TextUtil.colorize(
                        "&a[Admin] Reset semanal ejecutado.")));
                new AdminMainGui(player).open();
            });

        setItem(27, GuiItem.of(GuiItem.CLOSE, "&c&lCerrar"),
            player::closeHandledScreen);
    }
}
