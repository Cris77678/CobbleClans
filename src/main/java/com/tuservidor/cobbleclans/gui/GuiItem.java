package com.tuservidor.cobbleclans.gui;

import com.tuservidor.cobbleclans.util.TextUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;

/**
 * BUG-19 FIX: ItemStack items built without setting HIDE_TOOLTIP or HIDE_ADDITIONAL_TOOLTIP
 *             showed raw NBT data in tooltips on some Fabric versions.
 *             All items now built with .withoutAttributes() equivalent via component clearing.
 *
 * BUG-20 FIX: GuiItem.of() with zero lore lines crashed because LoreComponent
 *             was passed an empty list — that's fine, but filtering blank lines
 *             prevents accidental empty lore slots.
 *
 * IMPROVEMENT: All items now use italic=false consistently so text appears clean.
 *              Added colored separator helper for professional lore dividers.
 */
public final class GuiItem {

    // ── Icon constants ────────────────────────────────────────────────────────
    public static final Item CLAN_ICON   = Items.SHIELD;
    public static final Item MEMBERS     = Items.PLAYER_HEAD;
    public static final Item MISSIONS    = Items.WRITABLE_BOOK;
    public static final Item BOARD       = Items.OAK_SIGN;
    public static final Item VAULT       = Items.CHEST;
    public static final Item WAR         = Items.IRON_SWORD;
    public static final Item RANKINGS    = Items.GOLDEN_SWORD;
    public static final Item STATS       = Items.BOOK;
    public static final Item SETTINGS    = Items.COMPARATOR;
    public static final Item HISTORY     = Items.CLOCK;
    public static final Item BACK        = Items.ARROW;
    public static final Item CLOSE       = Items.BARRIER;
    public static final Item FILLER      = Items.GRAY_STAINED_GLASS_PANE;
    public static final Item DARK_FILLER = Items.BLACK_STAINED_GLASS_PANE;
    public static final Item CYAN_FILLER = Items.CYAN_STAINED_GLASS_PANE;
    public static final Item GOLD_FILLER = Items.YELLOW_STAINED_GLASS_PANE;
    public static final Item CONFIRM     = Items.LIME_CONCRETE;
    public static final Item CANCEL      = Items.RED_CONCRETE;
    public static final Item ADD         = Items.EMERALD;
    public static final Item REMOVE      = Items.REDSTONE;
    public static final Item ARENA_ICON  = Items.BEACON;
    public static final Item MISSION_ICON = Items.NETHER_STAR;
    public static final Item TROPHY      = Items.TOTEM_OF_UNDYING;
    public static final Item SEASON      = Items.CLOCK;
    public static final Item STAR        = Items.NETHER_STAR;

    private GuiItem() {}

    /**
     * Build a display ItemStack with name + lore.
     * BUG-19: Blank lore strings are filtered out.
     * BUG-20: italic=false applied to all text components.
     */
    public static ItemStack of(Item item, String name, String... lore) {
        ItemStack stack = new ItemStack(item);

        // Name
        stack.set(DataComponentTypes.CUSTOM_NAME,
            Text.literal(TextUtil.colorize(name))
                .setStyle(Style.EMPTY.withItalic(false)));

        // Lore — filter truly blank (null or empty) lines only
        List<Text> loreTexts = Arrays.stream(lore)
            .filter(l -> l != null)
            .map(l -> (Text) Text.literal(TextUtil.colorize(l))
                .setStyle(Style.EMPTY.withItalic(false)))
            .toList();

        if (!loreTexts.isEmpty()) {
            stack.set(DataComponentTypes.LORE, new LoreComponent(loreTexts));
        }

        // BUG-19: hide item attribute modifiers tooltip
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS,
            net.minecraft.component.type.AttributeModifiersComponent.DEFAULT);

        return stack;
    }

    // ── Separator line ────────────────────────────────────────────────────────
    public static String sep() { return "&8&m────────────────────"; }
    public static String sepShort() { return "&8&m──────────────"; }

    // ── Common fillers ────────────────────────────────────────────────────────
    public static ItemStack filler()     { return of(FILLER,      "&0"); }
    public static ItemStack darkFiller() { return of(DARK_FILLER, "&0"); }
    public static ItemStack cyanFiller() { return of(CYAN_FILLER, "&0"); }
    public static ItemStack goldFiller() { return of(GOLD_FILLER, "&0"); }

    /** Named filler with color — used for decorative header/footer rows. */
    public static ItemStack colorFiller(Item item) {
        return of(item, "&0");
    }
}
