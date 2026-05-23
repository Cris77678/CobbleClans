package com.tuservidor.cobbleclans.gui.admin;

import com.tuservidor.cobbleclans.gui.BaseGui;
import com.tuservidor.cobbleclans.gui.GuiItem;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.util.TextUtil;
import com.tuservidor.cobbleclans.war.Arena;
import com.tuservidor.cobbleclans.war.ArenaManager;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

public class AdminArenasGui extends BaseGui {

    public AdminArenasGui(ServerPlayerEntity player) {
        super(player, 6, "&8&l» &c[ADMIN] &b&lArenas");
    }

    @Override
    protected void build() {
        fillBorder(GuiItem.filler());

        List<Arena> all = ArenaManager.getAll();
        int[] slots = { 10,11,12,13,14,15,16,
                         19,20,21,22,23,24,25,
                         28,29,30,31,32,33,34 };

        for (int i = 0; i < Math.min(all.size(), slots.length); i++) {
            Arena arena = all.get(i);
            setItem(slots[i], buildArenaItem(arena),
                () -> toggleArena(arena));
        }

        setItem(4, GuiItem.of(GuiItem.ARENA_ICON,
            "&b&lArenas (" + all.size() + " total)",
            "&7Activas: &a" + ArenaManager.getActive().size(),
            "&7Click en una arena para activar/desactivar",
            "&8» Para crear: /clanadmin arena create <nombre> <mundo>"));

        setItem(47, GuiItem.of(GuiItem.ADD,
            "&a&lCrear Arena",
            "&8» /clanadmin arena create <nombre> <mundo>"),
            () -> {
                player.closeHandledScreen();
                player.sendMessage(Text.literal(TextUtil.colorize(
                    "&a[Admin] &7Usa: &f/clanadmin arena create <nombre> <mundo>")));
            });

        setItem(49, GuiItem.of(GuiItem.BACK, "&7← Volver"),
            () -> new AdminMainGui(player).open());
    }

    private net.minecraft.item.ItemStack buildArenaItem(Arena a) {
        return GuiItem.of(
            a.isActive() ? GuiItem.ARENA_ICON : Items.GRAY_CONCRETE,
            (a.isActive() ? "&a" : "&c") + a.getName(),
            "&7Mundo: &f" + a.getWorld(),
            "&7Configurada: " + (a.isFullyConfigured() ? "&a✔" : "&c✖"),
            "&7Lobby A: &f" + a.getLobbySpawnsA().size() + " puntos",
            "&7Lobby B: &f" + a.getLobbySpawnsB().size() + " puntos",
            "&7PvP A: &f" + a.getPvpSpawnsA().size() + " puntos",
            "&7PvP B: &f" + a.getPvpSpawnsB().size() + " puntos",
            "&7Pokémon A: &f" + a.getPokemonSpawnsA().size() + " puntos",
            "&7Pokémon B: &f" + a.getPokemonSpawnsB().size() + " puntos",
            " ",
            "&e» Click: " + (a.isActive() ? "Desactivar" : "Activar"));
    }

    private void toggleArena(Arena arena) {
        if (!arena.isFullyConfigured() && !arena.isActive()) {
            player.sendMessage(Text.literal(TextUtil.colorize(
                "&c[Admin] La arena no está completamente configurada.")));
            return;
        }
        arena.setActive(!arena.isActive());
        ArenaManager.save();
        ClansLogger.adminAction(player.getName().getString(),
            "TOGGLE_ARENA " + arena.getName() + " -> " + arena.isActive());
        player.sendMessage(Text.literal(TextUtil.colorize(
            "&a[Admin] Arena '" + arena.getName() + "' ahora: "
            + (arena.isActive() ? "&aACTIVA" : "&cINACTIVA"))));
        new AdminArenasGui(player).open();
    }
}
