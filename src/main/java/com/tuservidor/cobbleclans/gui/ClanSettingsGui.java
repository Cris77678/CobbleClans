package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.chat.ClanChatManager;
import com.tuservidor.cobbleclans.data.ClanStorage;
import com.tuservidor.cobbleclans.logging.ClansLogger;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMember;
import com.tuservidor.cobbleclans.model.ClanRank;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class ClanSettingsGui extends BaseGui {

    private final Clan     clan;
    private final ClanRank rank;

    public ClanSettingsGui(ServerPlayerEntity player, Clan clan) {
        super(player, 4, "&8» &7&lConfiguración &8— &7" + clan.getName());
        this.clan = clan;
        this.rank = clan.getMember(player.getUuid())
            .map(ClanMember::getRank).orElse(ClanRank.RECLUTA);
    }

    @Override
    protected void build() {
        fill(GuiItem.filler());
        for (int i = 0; i < 9; i++)   setItem(i,    GuiItem.darkFiller());
        for (int i = 27; i < 36; i++) setItem(i,    GuiItem.darkFiller());

        if (!rank.canEditSettings()) {
            setItem(13, GuiItem.of(Items.BARRIER,
                "&cSin permiso",
                "&7Solo el &6LÍDER &7puede editar la configuración."));
            setItem(27, GuiItem.of(GuiItem.BACK, "&7&l← Volver"),
                () -> new ClanMainGui(player, clan).open());
            return;
        }

        // ── Toggle open/closed ────────────────────────────────────────────────
        setItem(10, GuiItem.of(
            clan.isOpen() ? Items.LIME_CONCRETE : Items.RED_CONCRETE,
            clan.isOpen() ? "&a&lClan Abierto" : "&c&lClan Cerrado",
            GuiItem.sep(),
            clan.isOpen()
                ? "&7Cualquier jugador puede unirse con /clan join."
                : "&7Solo por invitación directa.",
            " ",
            "&e» Click para cambiar"),
            () -> {
                clan.setOpen(!clan.isOpen());
                ClanStorage.save(clan);
                new ClanSettingsGui(player, clan).open();
            });

        // ── Description ───────────────────────────────────────────────────────
        setItem(12, GuiItem.of(Items.WRITABLE_BOOK,
            "&e&lDescripción",
            GuiItem.sep(),
            "&7Actual: &f" + (clan.getDescription().isBlank() ? "&8Ninguna" : clan.getDescription()),
            " ",
            "&7Usa: &f/clan setdesc <texto>",
            "&e» Click para instrucciones"),
            () -> {
                player.closeHandledScreen();
                player.sendMessage(Text.literal(TextUtil.colorize(
                    "&e[Config] &7Usa &f/clan setdesc <descripción> &7para cambiarla.")));
            });

        // ── Emblem ────────────────────────────────────────────────────────────
        setItem(14, GuiItem.of(Items.SHIELD,
            "&d&lEmblema del Clan",
            GuiItem.sep(),
            "&7Actual: &f" + clan.getEmblem(),
            " ",
            "&7Usa: &f/clan setemblema <material>",
            "&7Ejemplo: &f/clan setemblema diamond_sword",
            "&e» Click para instrucciones"),
            () -> {
                player.closeHandledScreen();
                player.sendMessage(Text.literal(TextUtil.colorize(
                    "&e[Config] &7Usa &f/clan setemblema <material> &7(ej: diamond_sword).")));
            });

        // ── Disband ───────────────────────────────────────────────────────────
        setItem(16, GuiItem.of(Items.TNT,
            "&4&l⚠ Disolver Clan",
            GuiItem.sep(),
            "&cEsta acción es &l¡IRREVERSIBLE!",
            "&cTodos los miembros quedarán sin clan.",
            "&cTodos los datos serán eliminados.",
            " ",
            "&8» Usa: /clan disband confirm"),
            () -> {
                player.closeHandledScreen();
                player.sendMessage(Text.literal(TextUtil.colorize(
                    "&c&l⚠ &7Para disolver el clan escribe &f/clan disband confirm")));
            });

        // ── Back ──────────────────────────────────────────────────────────────
        setItem(28, GuiItem.of(GuiItem.BACK, "&7&l← Volver al menú"),
            () -> new ClanMainGui(player, clan).open());
    }
}
