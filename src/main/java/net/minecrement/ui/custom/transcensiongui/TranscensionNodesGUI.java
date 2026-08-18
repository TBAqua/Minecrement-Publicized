package net.minecrement.ui.custom.transcensiongui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.StatModifier;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Opens the Transcension upgrade-node tree.
 */
public class TranscensionNodesGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final DecimalFormat decimalFormat = new DecimalFormat("0.##");
    private static final Logger log = LoggerFactory.getLogger(TranscensionNodesGUI.class);

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Transcension Node Tree!");

        int size = inventory.getInnerSize();

        for (int i = 0; i < size; i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .customName(Component.empty())
                    .build());
        }

        inventory.setItemStack(10, createUpgradeItem(player, TreeUpgrade.PRESTIGE_MULTIPLIER_6));
        inventory.setItemStack(11, createUpgradeItem(player, TreeUpgrade.TRANSCENSION_MULTIPLIER_1));
        inventory.setItemStack(12, createUpgradeItem(player, TreeUpgrade.TRANSCENSION_MULTIPLIER_2));
        inventory.setItemStack(13, createUpgradeItem(player, TreeUpgrade.REBIRTH_MULTIPLIER_5));
        inventory.setItemStack(14, createUpgradeItem(player, TreeUpgrade.FORTUNE_MULTIPLIER_6));
        inventory.setItemStack(15, createUpgradeItem(player, TreeUpgrade.KEEP_TIER_75));
        inventory.setItemStack(16, createUpgradeItem(player, TreeUpgrade.XP_UPGRADE_5));

        inventory.setItemStack(19, createUpgradeItem(player, TreeUpgrade.XP_UPGRADE_6));
        inventory.setItemStack(20, createUpgradeItem(player, TreeUpgrade.MINING_SPEED_4));
        inventory.setItemStack(21, createUpgradeItem(player, TreeUpgrade.FORTUNE_MULTIPLIER_7));
        inventory.setItemStack(22, createUpgradeItem(player, TreeUpgrade.TRANSCENSION_MULTIPLIER_3));
        inventory.setItemStack(23, createUpgradeItem(player, TreeUpgrade.PRESTIGE_MULTIPLIER_7));
        inventory.setItemStack(24, createUpgradeItem(player, TreeUpgrade.XP_UPGRADE_7));
        inventory.setItemStack(25, createUpgradeItem(player, TreeUpgrade.TRANSCENSION_MULTIPLIER_4));

        inventory.setItemStack(28, createUpgradeItem(player, TreeUpgrade.RUNE_LUCK_TRANSCENSION));
        inventory.setItemStack(29, createUpgradeItem(player, TreeUpgrade.RUNE_BULK_TRANSCENSION));
        inventory.setItemStack(30, createUpgradeItem(player, TreeUpgrade.RUNE_SPEED_TRANSCENSION));
        inventory.setItemStack(31, createUpgradeItem(player, TreeUpgrade.RUNE_CLONE_TRANSCENSION));

        inventory.setItemStack(34, createUpgradeItem(player, TreeUpgrade.ASCENSION_AUTO_GAIN));

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            String treeTagString = event.getClickedItem().getTag(Tag.String("name"));
            if (treeTagString == null) return;

            TreeUpgrade clickedUpgrade;

            try {
                clickedUpgrade = TreeUpgrade.valueOf(treeTagString);
            } catch (IllegalArgumentException e) {
                log.error("Invalid tree upgrade: {}", treeTagString);
                return;
            }

            Map<String, Integer> treeUpgrades = new HashMap<>(PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES));

            if (!clickedUpgrade.arePrerequisitesMet(u -> treeUpgrades.getOrDefault(u.name(), 0))) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You must purchase the previous upgrade first!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            if (treeUpgrades.getOrDefault(clickedUpgrade.name(), 0) >= clickedUpgrade.getMaxLevel()) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You already have this upgrade!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            BigDouble transcension = PlayerData.getData(player, PlayerDataKey.TRANSCENSION);

            if (transcension.lt(clickedUpgrade.getCost())) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You cannot afford this upgrade."));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            String clickedUpgradeName = formatEnum(clickedUpgrade.name());

            double cost = clickedUpgrade.getCost();
            BigDouble newTranscension = transcension.sub(cost);
            PlayerData.setData(player, PlayerDataKey.TRANSCENSION, newTranscension);
            treeUpgrades.merge(clickedUpgrade.name(), 1, Integer::sum);
            PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, treeUpgrades);
            player.sendMessage(miniMessage.deserialize("<check> <green>You have purchased <medium_green>" + clickedUpgradeName + "<green>!"));
            player.playSound(StaticSounds.SUCCESS.getSound());

            PlayerData.updateTemporaryData(player);

            InventoryGUIHandler.openGUI(player, new TranscensionNodesGUI());

        });

        return inventory;
    }

    /**
     * Builds the display item for a Transcension-tree node: coloured by buy state, with its bonus, cost and ownership.
     * @param player the viewing player
     * @param upgrade the node
     * @return the node item
     */
    private static ItemStack createUpgradeItem(Player player, TreeUpgrade upgrade) {
        Map<String, Integer> owned = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);

        String nameString = formatEnum(upgrade.name());
        Material material;
        boolean isMaxed = owned.getOrDefault(upgrade.name(), 0) >= upgrade.getMaxLevel();
        boolean prereqMet = upgrade.arePrerequisitesMet(u -> owned.getOrDefault(u.name(), 0));

        if (isMaxed) {
            material = Material.LIME_STAINED_GLASS_PANE;
        } else if (prereqMet) {
            material = Material.YELLOW_STAINED_GLASS_PANE;
        } else {
            material = Material.RED_STAINED_GLASS_PANE;
        }

        double bonus = upgrade.getStatUpgradeValue();
        PlayerDataKey<?> bonusStat = upgrade.getStatKey();
        double cost = upgrade.getCost();
        PlayerDataKey<?> costCurrency = upgrade.getCostCurrency();
        StatModifier statModifier = upgrade.getStatModifier();

        double displayBonus = bonus;
        if (bonusStat == PlayerDataKey.WALK_SPEED) {
            displayBonus = bonus * 100;
        }

        String bonusString = "<" + bonusStat.name().toLowerCase() + ":" + displayBonus + ":" + statModifier.name().toLowerCase() + ":false:true>";
        if (upgrade.getDescription() != null) bonusString = upgrade.getDescription();

        if (bonusStat == PlayerDataKey.NONE && upgrade == TreeUpgrade.KEEP_TIER_75) {
            bonusString = "<medium_green>Tools and Armor <gray>only reset to <medium_green>Tier 75<gray>!";
        }

        ItemStack item = ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green>" + nameString))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_gold><bold>BONUS"),
                        miniMessage.deserialize("<!italic>" + bonusString),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_red><bold>COST"),
                        miniMessage.deserialize("<!italic><" + costCurrency.name().toLowerCase() + ":" + cost + ":none:false:true>")
                )
                .build();

        item = item.withTag(Tag.String("name"), upgrade.name());

        return item;
    }

    /**
     * Turns an UPPER_SNAKE_CASE enum name into a Title Case label.
     * @param nameString the enum constant name
     * @return the human-readable label
     */
    private static String formatEnum(String nameString) {
        nameString = nameString.toLowerCase();
        String[] arrayName = nameString.split("_");
        for (int i = 0; i < arrayName.length; i++) {
            arrayName[i] = arrayName[i].substring(0, 1).toUpperCase() + arrayName[i].substring(1);
        }
        nameString = String.join(" ", arrayName);

        return nameString;
    }

}
