package net.minecrement.ui.custom.purification;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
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

import java.util.Set;

/**
 * Repeatable Purification-shop upgrades bought with Purification currency.
 * Both start at a cost of 1 Purification and double each purchase.
 * Quality: +1 enchant Quality Multi per level. Rarity: +0.1% enchant roll rarity per level.
 */
public class PurificationUpgradesGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /** Cost (in Purification) to buy the next level given the current level: 2^level. */
    private static BigDouble costForLevel(long currentLevel) {
        return new BigDouble(2).pow((double) currentLevel);
    }

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Purification Upgrades");
        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        renderItems(player, inventory);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            if (event.getInventory() != inventory) return;

            int slot = event.getSlot();
            if (slot == 11) {
                tryBuy(player, PlayerDataKey.QUALITY_UPGRADE_LEVEL);
                renderItems(player, inventory);
            } else if (slot == 15) {
                tryBuy(player, PlayerDataKey.RARITY_UPGRADE_LEVEL);
                renderItems(player, inventory);
            } else if (slot == 22) {
                InventoryGUIHandler.openGUI(player, new PurificationGUI());
            }
        });

        return inventory;
    }

    /**
     * Renders the repeatable Purification upgrade items into the inventory.
     * @param player the viewing player
     * @param inventory the inventory to populate
     */
    private void renderItems(Player player, Inventory inventory) {
        BigDouble purification = PlayerData.getData(player, PlayerDataKey.PURIFICATION);

        long qualityLevel = PlayerData.getData(player, PlayerDataKey.QUALITY_UPGRADE_LEVEL);
        BigDouble qualityCost = costForLevel(qualityLevel);
        boolean canBuyQuality = purification.gte(qualityCost);
        ItemStack qualityItem = ItemStack.builder(Material.DIAMOND)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><aqua><bold>QUALITY MULTIPLIER"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Adds <aqua>+1 <gray>to every new <enchants> <gray>Quality Multi."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Level: <aqua>" + qualityLevel),
                        miniMessage.deserialize("<!italic><gray>Current bonus: <aqua>+" + qualityLevel + " <gray>quality"),
                        miniMessage.deserialize("<!italic><gray>Cost: <medium_gold>" + NumberFormatUtil.format(qualityCost) + " <purification>"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(canBuyQuality
                                ? "<!italic><medium_yellow>Click to upgrade!"
                                : "<!italic><red>You need more <purification><red>.")
                )
                .build();

        long rarityLevel = PlayerData.getData(player, PlayerDataKey.RARITY_UPGRADE_LEVEL);
        BigDouble rarityCost = costForLevel(rarityLevel);
        boolean canBuyRarity = purification.gte(rarityCost);
        String rarityBonus = formatTenth(rarityLevel);
        ItemStack rarityItem = ItemStack.builder(Material.NETHER_STAR)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><light_purple><bold>RARITY PERCENTAGE"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Adds <light_purple>+0.1% <gray>to your <enchants> <gray>roll rarity,"),
                        miniMessage.deserialize("<!italic><gray>pushing every roll toward higher tiers."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Level: <light_purple>" + rarityLevel),
                        miniMessage.deserialize("<!italic><gray>Current bonus: <light_purple>+" + rarityBonus + "% <gray>rarity"),
                        miniMessage.deserialize("<!italic><gray>Cost: <medium_gold>" + NumberFormatUtil.format(rarityCost) + " <purification>"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(canBuyRarity
                                ? "<!italic><medium_yellow>Click to upgrade!"
                                : "<!italic><red>You need more <purification><red>.")
                )
                .build();

        ItemStack backItem = ItemStack.builder(Material.ARROW)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><gray><bold>BACK"))
                .lore(miniMessage.deserialize("<!italic><medium_yellow>Return to Purification"))
                .build();

        inventory.setItemStack(11, qualityItem);
        inventory.setItemStack(15, rarityItem);
        inventory.setItemStack(22, backItem);
    }

    /** Renders an integer count of tenths as a decimal percentage string (e.g. 13 -> "1.3"). */
    private static String formatTenth(long tenths) {
        return (tenths / 10) + "." + (tenths % 10);
    }

    /**
     * Attempts to buy the next level of a Purification upgrade if the player can afford it.
     * @param player the buying player
     * @param levelKey the upgrade's level key
     */
    private void tryBuy(Player player, PlayerDataKey<Long> levelKey) {
        long level = PlayerData.getData(player, levelKey);
        BigDouble cost = costForLevel(level);
        BigDouble purification = PlayerData.getData(player, PlayerDataKey.PURIFICATION);

        if (!purification.gte(cost)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You need <medium_gold>" + NumberFormatUtil.format(cost) + " <purification> <red>for that upgrade."));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        PlayerData.setData(player, PlayerDataKey.PURIFICATION, purification.subtract(cost));
        PlayerData.setData(player, levelKey, level + 1);
        PlayerData.updateTemporaryData(player);

        player.sendMessage(miniMessage.deserialize("<check> <full_green>Upgrade purchased!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
    }
}
