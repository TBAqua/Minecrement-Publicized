package net.minecrement.ui.custom;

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

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Opens the Rebirth upgrade-node tree.
 */
public class RebirthNodesGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(RebirthNodesGUI.class);

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Rebirth Node Tree!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .customName(Component.empty())
                    .build());
        }

        inventory.setItemStack(11, createUpgradeItem(player, TreeUpgrade.RUNE_LUCK_REBIRTH));
        inventory.setItemStack(12, createUpgradeItem(player, TreeUpgrade.RUNE_BULK_REBIRTH));
        inventory.setItemStack(14, createUpgradeItem(player, TreeUpgrade.RUNE_SPEED_REBIRTH));
        inventory.setItemStack(15, createUpgradeItem(player, TreeUpgrade.RUNE_CLONE_REBIRTH));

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

            BigDouble rebirth = PlayerData.getData(player, PlayerDataKey.REBIRTH);
            if (rebirth.lt(clickedUpgrade.getCost())) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You cannot afford this upgrade."));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            double cost = clickedUpgrade.getCost();
            PlayerData.setData(player, PlayerDataKey.REBIRTH, rebirth.sub(cost));
            treeUpgrades.merge(clickedUpgrade.name(), 1, Integer::sum);
            PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, treeUpgrades);
            player.sendMessage(miniMessage.deserialize("<check> <green>You have purchased <medium_green>" + formatEnum(clickedUpgrade.name()) + "<green>!"));
            player.playSound(StaticSounds.SUCCESS.getSound());

            PlayerData.updateTemporaryData(player);
            InventoryGUIHandler.openGUI(player, new RebirthNodesGUI());
        });

        return inventory;
    }

    /**
     * Builds the display item for a Rebirth-tree node: coloured by buy state, with its bonus, cost and ownership.
     * @param player the viewing player
     * @param upgrade the node
     * @return the node item
     */
    private static ItemStack createUpgradeItem(Player player, TreeUpgrade upgrade) {
        Map<String, Integer> owned = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);

        boolean isMaxed = owned.getOrDefault(upgrade.name(), 0) >= upgrade.getMaxLevel();
        boolean prereqMet = upgrade.arePrerequisitesMet(u -> owned.getOrDefault(u.name(), 0));

        Material material;
        if (isMaxed) material = Material.LIME_STAINED_GLASS_PANE;
        else if (prereqMet) material = Material.YELLOW_STAINED_GLASS_PANE;
        else material = Material.RED_STAINED_GLASS_PANE;

        PlayerDataKey<?> bonusStat = upgrade.getStatKey();
        double bonus = upgrade.getStatUpgradeValue();
        StatModifier statModifier = upgrade.getStatModifier();
        double cost = upgrade.getCost();
        PlayerDataKey<?> costCurrency = upgrade.getCostCurrency();

        String bonusString = "<" + bonusStat.name().toLowerCase() + ":" + bonus + ":" + statModifier.name().toLowerCase() + ":false:true>";

        ItemStack item = ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green>" + formatEnum(upgrade.name())))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_gold><bold>BONUS"),
                        miniMessage.deserialize("<!italic>" + bonusString),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_red><bold>COST"),
                        miniMessage.deserialize("<!italic><" + costCurrency.name().toLowerCase() + ":" + cost + ":none:false:true>")
                )
                .build();

        return item.withTag(Tag.String("name"), upgrade.name());
    }

    /**
     * Turns an UPPER_SNAKE_CASE enum name into a Title Case label.
     * @param nameString the enum constant name
     * @return the human-readable label
     */
    private static String formatEnum(String nameString) {
        String[] parts = nameString.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
        return sb.toString().trim();
    }
}
