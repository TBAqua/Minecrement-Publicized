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
 * The Purification reward screen: shows 3 rolled enchants, lets the player reroll all 3 for an
 * escalating shard cost (25 -> 50 -> 75... resets on pick), and pick exactly 1 to keep.
 */
public class EnchantClaimGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final int REROLL_SLOT = 22;

    /** Centered enchant slots for the given option count (4 = "ooxxoxxoo", 3 = "ooxoxoxoo"). */
    private static int[] slotsFor(int count) {
        return count >= 4 ? new int[]{11, 12, 14, 15} : new int[]{11, 13, 15};
    }

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Choose an Enchant!");
        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        List<String> pending = PlayerData.getData(player, PlayerDataKey.PENDING_PURIFY_ENCHANTS);
        long rerollCost = PlayerData.getData(player, PlayerDataKey.PURIFY_REROLL_COST);

        int[] enchantSlots = slotsFor(pending.size());
        Map<Integer, Enchant> bySlot = new HashMap<>();
        for (int i = 0; i < enchantSlots.length && i < pending.size(); i++) {
            Enchant enchant = Enchant.decode(pending.get(i));
            if (enchant == null) continue;
            bySlot.put(enchantSlots[i], enchant);
            inventory.setItemStack(enchantSlots[i], buildEnchantItem(enchant));
        }

        inventory.setItemStack(REROLL_SLOT, ItemStack.builder(Material.ENDER_EYE)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_yellow><bold>REROLL ALL"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Reroll all " + pending.size() + " enchants for <shard:" + rerollCost + ":none:false:true><medium_purple>s<gray>."),
                        miniMessage.deserialize("<!italic><dark_gray>Cost rises by 25 each reroll until you pick."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to reroll!")
                )
                .build());

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            if (event.getInventory() != inventory) return;
            int slot = event.getSlot();

            if (slot == REROLL_SLOT) {
                double shards = PlayerData.getData(player, PlayerDataKey.SHARD);
                if (shards < rerollCost) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You don't have enough shards to reroll!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                PlayerData.setData(player, PlayerDataKey.SHARD, shards - rerollCost);
                List<String> rerolled = new ArrayList<>();
                for (int i = 0; i < pending.size(); i++) rerolled.add(EnchantHandler.roll(player).encode());
                PlayerData.setData(player, PlayerDataKey.PENDING_PURIFY_ENCHANTS, rerolled);
                PlayerData.setData(player, PlayerDataKey.PURIFY_REROLL_COST, rerollCost + 25);
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, new EnchantClaimGUI());
                return;
            }

            Enchant picked = bySlot.get(slot);
            if (picked == null) return;

            EnchantHandler.add(player, picked);
            PlayerData.setData(player, PlayerDataKey.PENDING_PURIFY_ENCHANTS, new ArrayList<>());
            PlayerData.setData(player, PlayerDataKey.PURIFY_REROLL_COST, 25L);
            player.sendMessage(miniMessage.deserialize("<check> <green>You claimed a " + picked.type().getColor() + picked.type().getDisplayName() + " <green>enchant! Open <medium_yellow>/enchants<green> to equip it."));
            player.playSound(StaticSounds.SUCCESS.getSound());
            player.closeInventory();
        });

        return inventory;
    }

    /**
     * Builds the display item for a claimable enchant: its level, quality and per-stat multipliers.
     * @param enchant the enchant
     * @return the enchant item
     */
    private ItemStack buildEnchantItem(Enchant enchant) {
        EnchantType type = enchant.type();
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Level: <medium_gold>" + roman(enchant.level())));
        lore.add(miniMessage.deserialize("<!italic><gray>Quality: <medium_gold>" + NumberFormatUtil.format(enchant.quality())));
        lore.add(miniMessage.deserialize(""));
        for (EnchantType.Effect effect : type.getEffects()) {
            io.github.ad417.BreakInfinity.BigDouble mult = effect.multiplier(enchant.level(), enchant.quality());
            lore.add(miniMessage.deserialize("<!italic><dark_gray> ♦ <white>" + NumberFormatUtil.format(mult) + "x <" + effect.stat().name().toLowerCase() + ">"));
        }
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><medium_yellow>Click to pick this enchant!"));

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
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
            default -> String.valueOf(n);
        };
    }

}
