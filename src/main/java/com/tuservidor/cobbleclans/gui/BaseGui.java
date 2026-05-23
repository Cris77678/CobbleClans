package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BaseGui — chest-based GUI framework.
 *
 * BUG-01 FIX: onSlotClick no llamaba super() → jugadores podían robar ítems
 *             arrastrando desde el inventario del jugador al GUI.
 * BUG-02 FIX: CLICK_MAPS nunca se limpiaban al cerrar → memory leak acumulativo.
 *             Ahora se limpian en close() del ScreenHandler.
 * BUG-03 FIX: quickMove devolvía EMPTY pero no bloqueaba shift+click correctamente
 *             en todos los slots — ahora se bloquea cualquier acción de movimiento.
 */
public abstract class BaseGui {

    public static final ConcurrentHashMap<UUID, Map<Integer, Runnable>> CLICK_MAPS
        = new ConcurrentHashMap<>();

    protected final ServerPlayerEntity player;
    protected final int    rows;
    protected final String title;
    protected final SimpleInventory          inventory;
    protected final Map<Integer, Runnable>   clickHandlers = new HashMap<>();

    protected BaseGui(ServerPlayerEntity player, int rows, String title) {
        this.player    = player;
        this.rows      = rows;
        this.title     = title;
        this.inventory = new SimpleInventory(rows * 9);
    }

    protected abstract void build();

    protected void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= rows * 9) return;
        inventory.setStack(slot, stack);
    }

    protected void setItem(int slot, ItemStack stack, Runnable onClick) {
        if (slot < 0 || slot >= rows * 9) return;
        inventory.setStack(slot, stack);
        clickHandlers.put(slot, onClick);
    }

    /** Fill ALL empty slots. */
    protected void fill(ItemStack filler) {
        for (int i = 0; i < rows * 9; i++)
            if (inventory.getStack(i).isEmpty()) inventory.setStack(i, filler.copy());
    }

    /** Fill only the border row/column slots. */
    protected void fillBorder(ItemStack filler) {
        int size = rows * 9;
        for (int i = 0; i < 9; i++)            inventory.setStack(i, filler.copy());
        for (int i = size - 9; i < size; i++)  inventory.setStack(i, filler.copy());
        for (int r = 1; r < rows - 1; r++) {
            inventory.setStack(r * 9,     filler.copy());
            inventory.setStack(r * 9 + 8, filler.copy());
        }
    }

    public void open() {
        build();
        CLICK_MAPS.put(player.getUuid(), clickHandlers);

        ScreenHandlerType<?> type = switch (rows) {
            case 3  -> ScreenHandlerType.GENERIC_9X3;
            case 4  -> ScreenHandlerType.GENERIC_9X4;
            case 5  -> ScreenHandlerType.GENERIC_9X5;
            default -> ScreenHandlerType.GENERIC_9X6;
        };

        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
            (syncId, inv, p) -> new ClansScreenHandler(type, syncId, inv, inventory, rows),
            Text.literal(TextUtil.colorize(title))
        ));
    }

    protected static String colorize(String s) { return TextUtil.colorize(s); }

    // ── Custom ScreenHandler ──────────────────────────────────────────────────

    public static class ClansScreenHandler extends GenericContainerScreenHandler {

        public ClansScreenHandler(ScreenHandlerType<?> type, int syncId,
                                   PlayerInventory playerInventory,
                                   Inventory inventory, int rows) {
            super(type, syncId, playerInventory, inventory, rows);
        }

        @Override
        public void onSlotClick(int slotIndex, int button,
                                 SlotActionType actionType, PlayerEntity player) {
            // BUG-01 FIX: Block ALL inventory manipulation inside the GUI.
            // Never call super() — prevents item theft via drag/shift-click.
            int guiSize = this.getRows() * 9;
            if (slotIndex >= 0 && slotIndex < guiSize) {
                // Only trigger click handler; ignore any item movement
                if (actionType == SlotActionType.PICKUP
                        || actionType == SlotActionType.QUICK_MOVE
                        || actionType == SlotActionType.CLONE) {
                    Map<Integer, Runnable> handlers = CLICK_MAPS.get(player.getUuid());
                    if (handlers != null) {
                        Runnable handler = handlers.get(slotIndex);
                        if (handler != null) handler.run();
                    }
                }
            }
            // Do NOT call super — blocks all item movement
        }

        @Override
        public void onClosed(PlayerEntity player) {
            super.onClosed(player);
            // BUG-02 FIX: Clean up click map on close to prevent memory leak
            CLICK_MAPS.remove(player.getUuid());
        }

        @Override public boolean canUse(PlayerEntity player) { return true; }

        // BUG-03 FIX: Block shift+click item movement entirely
        @Override public ItemStack quickMove(PlayerEntity player, int slot) {
            return ItemStack.EMPTY;
        }
    }
}
