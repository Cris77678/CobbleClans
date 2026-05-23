package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.data.MissionStorage;
import com.tuservidor.cobbleclans.model.Clan;
import com.tuservidor.cobbleclans.model.ClanMission;
import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

import java.time.DayOfWeek;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

public class ClanMissionsGui extends BaseGui {

    private final Clan clan;

    public ClanMissionsGui(ServerPlayerEntity player, Clan clan) {
        super(player, 6, "&8» &a&l✦ Misiones &8— &7" + clan.getName());
        this.clan = clan;
    }

    @Override
    protected void build() {
        for (int i = 0; i < 9; i++)   setItem(i,    GuiItem.darkFiller());
        for (int i = 45; i < 54; i++) setItem(i,    GuiItem.darkFiller());
        for (int r = 1; r < 5; r++) {
            setItem(r * 9,     GuiItem.filler());
            setItem(r * 9 + 8, GuiItem.filler());
        }

        List<ClanMission> active = MissionStorage.getActive();
        long completed = active.stream().filter(m -> m.isCompletedBy(clan.getId())).count();

        // ── Header ────────────────────────────────────────────────────────────
        ZonedDateTime nextReset = ZonedDateTime.now(ZoneOffset.UTC)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
            .withHour(0).withMinute(0).withSecond(0);
        long secondsToReset = (nextReset.toEpochSecond()
            - ZonedDateTime.now(ZoneOffset.UTC).toEpochSecond());

        setItem(4, GuiItem.of(GuiItem.MISSION_ICON,
            "&a&l✦ Misiones Semanales",
            GuiItem.sep(),
            "&7Completa misiones para llenar la &6Bóveda.",
            "&7Las misiones se reinician los &eLunes 00:00 UTC.",
            " ",
            "&7Activas: &f" + active.size(),
            "&7Completadas: &a" + completed + "&7/&f" + active.size(),
            "&7Próximo reset: &e" + TextUtil.formatSeconds(secondsToReset)));

        // ── Mission slots ─────────────────────────────────────────────────────
        int[] slots = {
            10,11,12,13,14,15,16,
            19,20,21,22,23,24,25,
            28,29,30,31,32,33,34,
            37,38,39,40,41,42,43
        };

        for (int i = 0; i < Math.min(active.size(), slots.length); i++) {
            ClanMission mission = active.get(i);
            boolean done  = mission.isCompletedBy(clan.getId());
            int current   = MissionStorage.getProgress(clan.getId(), mission.getId());
            int target    = mission.getTargetValue();
            int pct       = target > 0 ? Math.min(100, (current * 100) / target) : 0;
            String bar    = TextUtil.progressBar(current, target, 16,
                done ? "&a" : "&6", "&8");

            setItem(slots[i], GuiItem.of(
                done ? Items.LIME_CONCRETE : GuiItem.MISSION_ICON,
                (done ? "&a&l✔ " : mission.difficultyColor() + "&l")
                    + mission.getTitle(),
                GuiItem.sep(),
                "&7" + mission.getDescription(),
                " ",
                "&7Tipo: " + mission.getType().formatted()
                    + " &8| &7Dif: " + mission.difficultyColor() + mission.getDifficulty().name(),
                "&7Progreso: " + (done
                    ? "&a&lCOMPLETADA ✔"
                    : "&f" + current + "&7/&f" + target + " &8(" + pct + "%)"),
                bar,
                " ",
                "&7Recompensa bóveda: &a" + mission.getVaultReward().summary()));
        }

        if (active.isEmpty()) {
            setItem(22, GuiItem.of(Items.BARRIER,
                "&c&lSin misiones activas",
                GuiItem.sep(),
                "&7El staff no ha configurado misiones.",
                "&7Contacta con un administrador."));
        }

        setItem(49, GuiItem.of(GuiItem.BACK, "&7&l← Volver al menú"),
            () -> new ClanMainGui(player, clan).open());
    }
}
