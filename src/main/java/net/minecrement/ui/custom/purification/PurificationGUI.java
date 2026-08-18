package net.minecrement.ui.custom.purification;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.commands.AutoMineCommand;
import net.minecrement.multiplier.Multiplier;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.enchants.EnchantClaimGUI;
import net.minecrement.ui.custom.enchants.EnchantsGUI;
import net.minecrement.ui.custom.singularity.MainTree;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minecrement.util.SingularityResetHelper;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.List;
import java.util.Set;

/**
 * Opens the Purification hub menu, showing Purification progress and the deep-reset action.
 */
public class PurificationGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Purification!");
        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        boolean canPurify = SingularityResetHelper.canPurify(player);
        BigDouble purifications = PlayerData.getData(player, PlayerDataKey.PURIFICATION);
        long permanencePoints = PlayerData.getData(player, PlayerDataKey.PERMANENCE_POINTS);
        BigDouble multiplier = Multiplier.getPurificationMultiplier(player);
        List<String> pending = PlayerData.getData(player, PlayerDataKey.PENDING_PURIFY_ENCHANTS);

        ItemStack purifyItem = ItemStack.builder(canPurify ? Material.NETHER_STAR : Material.BARRIER)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><full_green><bold>PURIFY"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><purification> <full_red><bold>RESETS EVERYTHING<reset><gray>, including"),
                        miniMessage.deserialize("<!italic><gray>your <singularity><gray>, all tree upgrades and resets."),
                        miniMessage.deserialize("<!italic><dark_gray>(Permanented upgrades, <enchants> <dark_gray>and lifetime stats are kept.)"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Rewards: <medium_green>+1 <permanence> <medium_green>Point<gray>, <medium_green>+1 <purification><gray>,"),
                        miniMessage.deserialize("<!italic><gray>a <medium_green>3-<enchants> <medium_green>choice<gray>, and a growing multiplier to"),
                        miniMessage.deserialize("<!italic><singularity><gray>, <fortune> <gray>and the 4 reset layers."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(canPurify
                                ? "<!italic><medium_yellow>Click to Purify!"
                                : "<!italic><red>You need <singularity:" + SingularityResetHelper.PURIFICATION_THRESHOLD + ":none:false:true> <red>to Purify.")
                )
                .build();

        ItemStack statsItem = ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_gold><bold>PURIFICATION STATS"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><purification><gray>: <medium_gold>" + NumberFormatUtil.format(purifications.toDouble())),
                        miniMessage.deserialize("<!italic><gray>Reward multiplier: <medium_gold>" + NumberFormatUtil.format(multiplier.toDouble()) + "x"),
                        miniMessage.deserialize("<!italic><dark_gray>(to <singularity><dark_gray>, <fortune><dark_gray> and the 4 reset layers)"),
                        miniMessage.deserialize("<!italic><permanence> <gray>Points: <medium_green>" + permanencePoints)
                )
                .build();

        ItemStack enchantsItem = ItemStack.builder(Material.ENCHANTED_BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><enchants>"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to view and equip your <enchants>")
                )
                .build();

        ItemStack permanenceItem = ItemStack.builder(Material.END_CRYSTAL)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>PERMANENCE"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Spend <permanence> <gray>Points to make Singularity"),
                        miniMessage.deserialize("<!italic><gray>upgrades survive <purification><gray>."),
                        miniMessage.deserialize("<!italic><permanence> <gray>Points: <medium_green>" + permanencePoints),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><red><bold>YOU CAN PICK ANY TREE UPGRADE"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open the <permanence> <medium_yellow>Tree")
                )
                .build();

        ItemStack upgradesItem = ItemStack.builder(Material.ANVIL)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_gold><bold>ENCHANT UPGRADES"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Spend <purification> <gray>on repeatable upgrades to"),
                        miniMessage.deserialize("<!italic><gray>your <enchants> <gray>Quality Multi and roll rarity."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open Purification Upgrades")
                )
                .build();

        inventory.setItemStack(4, upgradesItem);
        inventory.setItemStack(10, purifyItem);
        inventory.setItemStack(12, statsItem);
        inventory.setItemStack(14, enchantsItem);
        inventory.setItemStack(16, permanenceItem);

        ItemStack claimItem = null;
        if (!pending.isEmpty()) {
            claimItem = ItemStack.builder(Material.CHEST)
                    .hideExtraTooltip()
                    .customName(miniMessage.deserialize("<!italic><medium_green><bold>UNCLAIMED <enchants>"))
                    .lore(
                            miniMessage.deserialize(""),
                            miniMessage.deserialize("<!italic><gray>You have an enchant choice waiting!"),
                            miniMessage.deserialize(""),
                            miniMessage.deserialize("<!italic><medium_yellow>Click to choose your enchant")
                    )
                    .build();
            inventory.setItemStack(22, claimItem);
        }
        final ItemStack claimItemRef = claimItem;

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            if (event.getInventory() != inventory) return;
            ItemStack clicked = event.getClickedItem();

            if (clicked.equals(enchantsItem)) {
                InventoryGUIHandler.openGUI(player, new EnchantsGUI());
                return;
            }

            if (clicked.equals(permanenceItem)) {
                InventoryGUIHandler.openGUI(player, new MainTree(true));
                return;
            }

            if (clicked.equals(upgradesItem)) {
                InventoryGUIHandler.openGUI(player, new PurificationUpgradesGUI());
                return;
            }

            if (claimItemRef != null && clicked.equals(claimItemRef)) {
                InventoryGUIHandler.openGUI(player, new EnchantClaimGUI());
                return;
            }

            if (clicked.equals(purifyItem)) {
                if (!SingularityResetHelper.canPurify(player)) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>You need <singularity:" + SingularityResetHelper.PURIFICATION_THRESHOLD + ":none:false:true> <red>to Purify."));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                if (!PlayerData.getData(player, PlayerDataKey.PENDING_PURIFY_ENCHANTS).isEmpty()) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Claim your pending enchant before purifying again!"));
                    player.playSound(StaticSounds.ERROR.getSound());
                    return;
                }

                SingularityResetHelper.performPurification(player);

                if (PlayerData.getData(player, PlayerDataKey.AUTO_MINE)) {
                    AutoMineCommand.startAutoMineTask(player);
                } else {
                    AutoMineCommand.stopAutoMineTask(player, true);
                }

                player.sendMessage(miniMessage.deserialize("<check> <full_green>You have <bold>PURIFIED</bold>! Choose your enchant reward."));
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, new EnchantClaimGUI());
            }
        });

        return inventory;
    }
}
