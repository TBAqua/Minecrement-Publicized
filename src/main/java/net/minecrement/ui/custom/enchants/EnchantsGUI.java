package net.minecrement.ui.custom.enchants;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.enchants.Enchant;
import net.minecrement.enchants.EnchantHandler;
import net.minecrement.enchants.EnchantType;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The {@code /enchants} menu. Shows the player's equipped enchant slots (locked past their slot count),
 * a paginated grid of owned-but-unequipped enchants, and an info book listing their level-roll
 * chances. Left-clicking equips or unequips; right-clicking an owned enchant three times deletes it.
 */
public class EnchantsGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private static final int[] EQUIP_SLOTS = {10, 12, 14, 16};
    private static final int[] OWNED_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private static final int PREV_SLOT = 39;
    private static final int PAGE_SLOT = 40;
    private static final int NEXT_SLOT = 41;
    private static final int PAGE_SIZE = OWNED_SLOTS.length;

    private final int page;

    /** Right-click-to-delete progress per enchant, tracked within this open instance. */
    private final Map<String, Integer> deleteClicks = new HashMap<>();

    /** Opens the menu on the first page. */
    public EnchantsGUI() { this(0); }

    /**
     * @param page the zero-based page of owned enchants to show
     */
    public EnchantsGUI(int page) { this.page = Math.max(0, page); }

    /**
     * Builds and opens the enchants menu and wires equip/unequip/delete and pagination clicks.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Enchants!");
        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        int maxSlots = EnchantHandler.getMaxSlots(player);
        List<Enchant> equipped = EnchantHandler.getEquipped(player);

        List<String> equippedIds = EnchantHandler.getEquippedIds(player);
        List<Enchant> unequipped = new ArrayList<>();
        for (Enchant e : EnchantHandler.getOwned(player)) {
            if (!equippedIds.contains(e.id())) unequipped.add(e);
        }

        int totalPages = Math.max(1, (int) Math.ceil(unequipped.size() / (double) PAGE_SIZE));
        int currentPage = Math.min(page, totalPages - 1);

        Map<Integer, Enchant> equippedBySlot = new HashMap<>();
        Map<Integer, Enchant> ownedBySlot = new HashMap<>();

        double rarityBonus = PlayerData.getData(player, PlayerDataKey.MINIMUM_RARITY);
        double[] chances = EnchantHandler.levelChances(player);
        List<net.kyori.adventure.text.Component> infoLore = new ArrayList<>();
        infoLore.add(miniMessage.deserialize(""));
        infoLore.add(miniMessage.deserialize("<!italic><gray>Equipped: <medium_green>" + equipped.size() + "<gray>/<medium_green>" + maxSlots));
        infoLore.add(miniMessage.deserialize(""));
        infoLore.add(miniMessage.deserialize("<!italic><medium_gold>Level Roll Chances<gray>:"));
        for (int level = 1; level <= chances.length; level++) {
            infoLore.add(miniMessage.deserialize("<!italic><dark_gray> ♦ <gray>Level <white>" + roman(level) + "<gray>: <medium_gold>" + formatPercent(chances[level - 1])));
        }
        infoLore.add(miniMessage.deserialize("<!italic><dark_gray>(Includes your <light_purple>+" + formatPercent(rarityBonus / 100.0) + " <dark_gray>rarity bonus.)"));
        infoLore.add(miniMessage.deserialize(""));
        infoLore.add(miniMessage.deserialize("<!italic><dark_gray>Left-click an enchant to equip/unequip."));
        infoLore.add(miniMessage.deserialize("<!italic><dark_gray>Right-click an owned enchant 3x to delete it."));

        inventory.setItemStack(4, ItemStack.builder(Material.ENCHANTED_BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><enchants>"))
                .lore(infoLore)
                .build());

        for (int i = 0; i < EQUIP_SLOTS.length; i++) {
            int slot = EQUIP_SLOTS[i];
            if (i < equipped.size()) {
                Enchant e = equipped.get(i);
                equippedBySlot.put(slot, e);
                inventory.setItemStack(slot, buildEnchantItem(e, true, false));
            } else if (i < maxSlots) {
                inventory.setItemStack(slot, ItemStack.builder(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                        .hideExtraTooltip()
                        .customName(miniMessage.deserialize("<!italic><gray>Empty <enchants> <gray>Slot"))
                        .lore(miniMessage.deserialize("<!italic><dark_gray>Left-click an owned enchant to equip it here."))
                        .build());
            } else {
                inventory.setItemStack(slot, ItemStack.builder(Material.RED_STAINED_GLASS_PANE)
                        .hideExtraTooltip()
                        .customName(miniMessage.deserialize("<!italic><red>Locked <enchants> <red>Slot"))
                        .lore(miniMessage.deserialize("<!italic><dark_gray>Buy the <enchants> <dark_gray>Slot Pass to unlock a 4th slot."))
                        .build());
            }
        }

        int start = currentPage * PAGE_SIZE;
        for (int i = 0; i < OWNED_SLOTS.length; i++) {
            int index = start + i;
            if (index >= unequipped.size()) break;
            Enchant e = unequipped.get(index);
            ownedBySlot.put(OWNED_SLOTS[i], e);
            inventory.setItemStack(OWNED_SLOTS[i], buildEnchantItem(e, false, true));
        }

        if (currentPage > 0) {
            inventory.setItemStack(PREV_SLOT, ItemStack.builder(Material.ARROW)
                    .hideExtraTooltip()
                    .customName(miniMessage.deserialize("<!italic><medium_yellow>Previous Page"))
                    .build());
        }
        if (currentPage < totalPages - 1) {
            inventory.setItemStack(NEXT_SLOT, ItemStack.builder(Material.ARROW)
                    .hideExtraTooltip()
                    .customName(miniMessage.deserialize("<!italic><medium_yellow>Next Page"))
                    .build());
        }
        inventory.setItemStack(PAGE_SLOT, ItemStack.builder(Material.PAPER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><gray>Page <medium_green>" + (currentPage + 1) + "<gray>/<medium_green>" + totalPages))
                .build());

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            if (event.getInventory() != inventory) return;
            int slot = event.getSlot();
            boolean rightClick = event.getClick() instanceof Click.Right;

            if (slot == PREV_SLOT && currentPage > 0) {
                InventoryGUIHandler.openGUI(player, new EnchantsGUI(currentPage - 1));
                return;
            }
            if (slot == NEXT_SLOT && currentPage < totalPages - 1) {
                InventoryGUIHandler.openGUI(player, new EnchantsGUI(currentPage + 1));
                return;
            }

            Enchant equippedEnchant = equippedBySlot.get(slot);
            if (equippedEnchant != null) {
                EnchantHandler.unequip(player, equippedEnchant.id());
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, new EnchantsGUI(currentPage));
                return;
            }

            Enchant ownedEnchant = ownedBySlot.get(slot);
            if (ownedEnchant == null) return;

            if (rightClick) {
                int clicks = deleteClicks.merge(ownedEnchant.id(), 1, Integer::sum);
                if (clicks >= 3) {
                    EnchantHandler.delete(player, ownedEnchant.id());
                    player.sendMessage(miniMessage.deserialize("<check> <green>Enchant deleted!"));
                    player.playSound(StaticSounds.SUCCESS.getSound());
                    InventoryGUIHandler.openGUI(player, new EnchantsGUI(currentPage));
                } else {
                    player.sendMessage(miniMessage.deserialize("<!italic><red>Right-click " + (3 - clicks) + " more time(s) to delete this enchant!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                }
                return;
            }

            if (EnchantHandler.equip(player, ownedEnchant.id())) {
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, new EnchantsGUI(currentPage));
            } else {
                player.sendMessage(miniMessage.deserialize("<x> <red>No free enchant slots! Unequip one first."));
                player.playSound(StaticSounds.ERROR.getSound());
            }
        });

        return inventory;
    }

    /**
     * Builds the display item for an enchant: its level, quality and per-stat multipliers, plus the
     * appropriate equip/unequip/delete hint.
     *
     * @param enchant    the enchant
     * @param equipped   whether it is currently equipped
     * @param showDelete whether to show the delete hint (owned, unequipped enchants)
     * @return the enchant item
     */
    private ItemStack buildEnchantItem(Enchant enchant, boolean equipped, boolean showDelete) {
        EnchantType type = enchant.type();
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Level: <medium_gold>" + roman(enchant.level())));
        lore.add(miniMessage.deserialize("<!italic><gray>Quality: <medium_gold>" + NumberFormatUtil.format(enchant.quality())));
        lore.add(miniMessage.deserialize(""));
        for (EnchantType.Effect effect : type.getEffects()) {
            io.github.ad417.BreakInfinity.BigDouble mult = effect.multiplier(enchant.level(), enchant.quality());
            String tag = effect.stat().name().toLowerCase();
            lore.add(miniMessage.deserialize("<!italic><dark_gray> ♦ <white>" + NumberFormatUtil.format(mult) + "x <" + tag + ">"));
        }
        lore.add(miniMessage.deserialize(""));
        if (equipped) {
            lore.add(miniMessage.deserialize("<!italic><medium_green>Equipped! <dark_gray>(left-click to unequip)"));
        } else {
            lore.add(miniMessage.deserialize("<!italic><medium_yellow>Left-click to equip"));
            if (showDelete) lore.add(miniMessage.deserialize("<!italic><red>Right-click 3x to delete"));
        }

        return ItemStack.builder(type.getMaterial())
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + type.getColor() + "<bold>" + type.getDisplayName() + " " + roman(enchant.level())))
                .lore(lore)
                .build();
    }

    /**
     * @param n a number 1-5
     * @return its Roman numeral (or the number itself outside that range)
     */
    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }

    /** Formats a 0-1 probability as a percentage string, trimming trailing zeros (e.g. 0.001 -> "0.1%", 0.75 -> "75%"). */
    private static String formatPercent(double chance) {
        double pct = Math.round(chance * 100.0 * 1000.0) / 1000.0;
        if (pct == Math.floor(pct)) return (long) pct + "%";
        return pct + "%";
    }
}
