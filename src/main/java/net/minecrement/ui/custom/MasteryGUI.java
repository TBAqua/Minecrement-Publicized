package net.minecrement.ui.custom;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.blocks.BlockHandler;
import net.minecrement.blocks.CustomBlock;
import net.minecrement.mastery.MasteryHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.runes.OpenableRune;
import net.minecrement.runes.RuneHandler;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * /mastery — lists every mine (or rune) with its Mastery XP, Level and Bonuses. 6-row bordered GUI
 * with an info book, a bonuses book, a Blocks/Runes toggle and page arrows.
 */
public class MasteryGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private static final Tag<String> MODE = Tag.String("mastery_mode");
    private static final Tag<Integer> PAGE = Tag.Integer("mastery_page");

    /** Inner content slots (rows 1-4, cols 1-7) of a 6-row inventory — 28 slots. */
    private static final int[] INNER_SLOTS;
    static {
        List<Integer> slots = new ArrayList<>();
        for (int row = 1; row <= 4; row++)
            for (int col = 1; col <= 7; col++)
                slots.add(row * 9 + col);
        INNER_SLOTS = slots.stream().mapToInt(Integer::intValue).toArray();
    }

    private static final int SLOT_PREV = 45;
    private static final int SLOT_INFO = 48;
    private static final int SLOT_BACK = 49;
    private static final int SLOT_BONUS = 50;
    private static final int SLOT_NEXT = 53;

    private final boolean runesMode;

    /** @param runesMode true to view Rune Mastery, false for Block (mine) Mastery. */
    public MasteryGUI(boolean runesMode) {
        this.runesMode = runesMode;
    }

    /**
     * Opens the Mastery list for this instance's mode, renders the first page and wires the back,
     * previous-page and next-page controls.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, runesMode ? "Rune Mastery!" : "Block Mastery!");
        inventory.setTag(MODE, runesMode ? "runes" : "blocks");
        inventory.setTag(PAGE, 0);
        inventory.setTag(Tag.Boolean("custom"), true);
        render(player, inventory);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();
            boolean runes = "runes".equals(inventory.getTag(MODE));

            if (slot == SLOT_BACK) {
                player.closeInventory();
                InventoryGUIHandler.openGUI(player, new MasterySelectGUI());
            } else if (slot == SLOT_PREV) {
                int page = inventory.getTag(PAGE);
                if (page > 0) {
                    inventory.setTag(PAGE, page - 1);
                    player.playSound(StaticSounds.UI_CLICK.getSound());
                    render(player, inventory);
                }
            } else if (slot == SLOT_NEXT) {
                int page = inventory.getTag(PAGE);
                if ((page + 1) * INNER_SLOTS.length < entryCount(runes)) {
                    inventory.setTag(PAGE, page + 1);
                    player.playSound(StaticSounds.UI_CLICK.getSound());
                    render(player, inventory);
                }
            }
        });

        return inventory;
    }

    /**
     * @param runes whether counting runes ({@code true}) or mines ({@code false})
     * @return the total number of entries for paging
     */
    private int entryCount(boolean runes) {
        return runes ? RuneHandler.getOpenableRunes().size() : BlockHandler.getBlocks().size();
    }

    /**
     * Draws the current page: the border, the page of mine/rune mastery items (sorted by order/coins),
     * the info, bonuses and back books, and the page arrows.
     *
     * @param player    the viewing player
     * @param inventory the inventory to render into
     */
    private void render(Player player, Inventory inventory) {
        boolean runes = "runes".equals(inventory.getTag(MODE));
        int page = inventory.getTag(PAGE);

        ItemStack border = ItemStack.builder(Material.BLACK_STAINED_GLASS_PANE)
                .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                .build();
        for (int i = 0; i < inventory.getInnerSize(); i++) inventory.setItemStack(i, border);

        if (runes) {
            List<OpenableRune> list = new ArrayList<>(RuneHandler.getOpenableRunes());
            list.sort(Comparator.comparingLong(OpenableRune::order).thenComparing(OpenableRune::id));
            int start = page * INNER_SLOTS.length;
            for (int i = 0; i < INNER_SLOTS.length; i++) {
                int idx = start + i;
                if (idx >= list.size()) { inventory.setItemStack(INNER_SLOTS[i], ItemStack.AIR); continue; }
                OpenableRune rune = list.get(idx);
                String name = "<medium_green><bold>" + rune.id().toUpperCase().replace("_", " ");
                inventory.setItemStack(INNER_SLOTS[i], masteryItem(player, rune.id(), name, rune.material(), true));
            }
        } else {
            List<CustomBlock> list = new ArrayList<>(BlockHandler.getBlocks());
            list.sort(Comparator.comparingDouble(CustomBlock::coins).thenComparing(CustomBlock::id));
            int start = page * INNER_SLOTS.length;
            for (int i = 0; i < INNER_SLOTS.length; i++) {
                int idx = start + i;
                if (idx >= list.size()) { inventory.setItemStack(INNER_SLOTS[i], ItemStack.AIR); continue; }
                CustomBlock block = list.get(idx);
                Material mat = iconMaterial(block);
                String name = block.displayName() != null && !block.displayName().isEmpty()
                        ? block.displayName() : block.id();
                inventory.setItemStack(INNER_SLOTS[i], masteryItem(player, block.id(), name, mat, false));
            }
        }

        inventory.setItemStack(SLOT_INFO, infoBook(runes));
        inventory.setItemStack(SLOT_BONUS, bonusBook(player));
        inventory.setItemStack(SLOT_BACK, backBook());

        boolean hasPrev = page > 0;
        boolean hasNext = (page + 1) * INNER_SLOTS.length < entryCount(runes);
        inventory.setItemStack(SLOT_PREV, arrow("<medium_yellow>Previous Page", hasPrev));
        inventory.setItemStack(SLOT_NEXT, arrow("<medium_yellow>Next Page", hasNext));
    }

    /**
     * Builds the display item for one mine or rune: its level, current/next Mastery XP and the bonus
     * exponent it grants to the relevant stats.
     *
     * @param player   the viewing player
     * @param id       the mine/rune id
     * @param name     the display name
     * @param material the icon material
     * @param isRune   {@code true} for a rune, {@code false} for a mine
     * @return the mastery entry item
     */
    private ItemStack masteryItem(Player player, String id, String name, Material material, boolean isRune) {
        double xp = isRune ? MasteryHandler.getRuneMasteryXp(player, id) : MasteryHandler.getBlockMasteryXp(player, id);
        int level = MasteryHandler.levelForXp(xp);
        double exponent = isRune ? MasteryHandler.runeMasteryExponent(player, id) : MasteryHandler.blockMasteryExponent(player, id);
        double bonusPct = (exponent - 1.0) * 100.0;
        String boostedStats = isRune ? "<rune_luck> <gray>& <rune_bulk>" : "<coins> <gray>& <xp>";

        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Mastery Level: <medium_yellow>" + level + "<gray>/<medium_yellow>" + MasteryHandler.MAX_LEVEL));
        double next = MasteryHandler.xpForNextLevel(level);
        if (next < 0) {
            lore.add(miniMessage.deserialize("<!italic><gray>Mastery XP: <medium_green>" + NumberFormatUtil.format(xp) + " <gray>(MAX)"));
        } else {
            lore.add(miniMessage.deserialize("<!italic><gray>Mastery XP: <white>" + NumberFormatUtil.format(xp) + "<gray>/<white>" + NumberFormatUtil.format(next)));
        }
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Bonus: <medium_green>^" + String.format("%.4f", exponent) + " " + boostedStats));
        lore.add(miniMessage.deserialize("<!italic><dark_gray>   (<medium_green>+" + String.format("%.2f", bonusPct) + "%<dark_gray> exponent)"));

        return ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + name))
                .lore(lore)
                .build();
    }

    /** Icon for a mine: its block material, or its configured {@code icon} (for ANY-type blocks), else stone. */
    private Material iconMaterial(CustomBlock block) {
        if (block.type() != null) return block.type().registry().material();
        String icon = block.icon();
        if (icon != null && !icon.isEmpty()) {
            Material mat = Material.fromKey(icon.contains(":") ? icon : "minecraft:" + icon);
            if (mat != null) return mat;
        }
        return Material.STONE;
    }

    /**
     * @param runes whether the menu is in rune mode
     * @return the "How Mastery Works" info book item
     */
    private ItemStack infoBook(boolean runes) {
        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Each mine and rune has its own <medium_yellow>Mastery<gray>."));
        lore.add(miniMessage.deserialize("<!italic><gray>Gain <mastery_xp_yield> <gray>by mining that mine, or by"));
        lore.add(miniMessage.deserialize("<!italic><gray>standing on & opening that rune."));
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Each level raises that mine's base <coins> <gray>& <xp>"));
        lore.add(miniMessage.deserialize("<!italic><gray>(or a rune's <rune_luck> <gray>& <rune_bulk><gray>) by an exponent."));
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Every <white>5<gray> maxed mines grants <medium_green>^1.05 <fortune> <gray>& <xp_yield>"));
        lore.add(miniMessage.deserialize("<!italic><gray>(maxed runes do the same for <rune_luck> <gray>& <rune_bulk><gray>)."));
        return ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_yellow><bold>How Mastery Works"))
                .lore(lore)
                .build();
    }

    /**
     * Builds the "Current Bonuses" book showing the player's maxed mine/rune counts and the global
     * exponents they grant, noting the all-maxed cap boost when it applies.
     *
     * @param player the viewing player
     * @return the bonuses book item
     */
    private ItemStack bonusBook(Player player) {
        int maxedBlocks = MasteryHandler.maxedBlockCount(player);
        int maxedRunes = MasteryHandler.maxedRuneCount(player);
        double blockExp = MasteryHandler.maxedBlocksExponent(player);
        double runeExp = MasteryHandler.maxedRunesExponent(player);

        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Maxed Mines: <medium_yellow>" + maxedBlocks));
        lore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <medium_green>^" + String.format("%.2f", blockExp) + " <fortune> <gray>& <xp_yield>"));
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Maxed Runes: <medium_yellow>" + maxedRunes));
        lore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <medium_green>^" + String.format("%.2f", runeExp) + " <rune_luck> <gray>& <rune_bulk>"));
        if (MasteryHandler.allBlocksMaxed(player) || MasteryHandler.allRunesMaxed(player)) {
            lore.add(miniMessage.deserialize(""));
            lore.add(miniMessage.deserialize("<!italic><medium_green>All maxed: per-mastery cap boosted by 1.1x!"));
        }
        return ItemStack.builder(Material.NETHER_STAR)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green><bold>Current Bonuses"))
                .lore(lore)
                .build();
    }

    /**
     * @return the "Back" item that returns to the Mastery select menu
     */
    private ItemStack backBook() {
        return ItemStack.builder(Material.BARRIER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_red><bold>Back"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to return to the Mastery menu!")
                )
                .build();
    }

    /**
     * Builds a page-arrow button, or invisible filler when the direction is unavailable.
     *
     * @param label  the arrow label
     * @param active whether the arrow can be clicked
     * @return the arrow item, or filler glass when inactive
     */
    private ItemStack arrow(String label, boolean active) {
        if (!active) {
            return ItemStack.builder(Material.BLACK_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build();
        }
        return ItemStack.builder(Material.ARROW)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + label))
                .build();
    }
}
