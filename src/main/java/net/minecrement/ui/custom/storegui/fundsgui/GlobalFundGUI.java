package net.minecrement.ui.custom.storegui.fundsgui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.GlobalFundHandler;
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
 * Opens the Global Fund menu for depositing Shards into the server-wide stat funds.
 */
public class GlobalFundGUI implements InventoryGUI {
    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Global Fund");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, Set.of())).build());
        }

        inventory.setItemStack(13, getExplanationItem());
        inventory.setItemStack(29, createFundItem(PlayerDataKey.FORTUNE, Material.LIME_DYE));
        inventory.setItemStack(33, createFundItem(PlayerDataKey.XP_YIELD, Material.EXPERIENCE_BOTTLE));

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            String statStr = event.getClickedItem().getTag(Tag.String("fund_stat"));
            if (statStr == null) return;

            PlayerDataKey<?> stat = PlayerDataKey.valueOf(statStr);
            double playerShards = PlayerData.getData(player, PlayerDataKey.SHARD);

            if (playerShards >= 100) {
                PlayerData.setData(player, PlayerDataKey.SHARD, playerShards - 100);
                GlobalFundHandler.deposit(stat, 100);
                player.playSound(StaticSounds.SUCCESS.getSound());
                InventoryGUIHandler.openGUI(player, this);
            } else {
                player.sendMessage(miniMessage.deserialize("<x> <red>You need <shard:100:none:false:true> <red>to deposit!"));
                player.playSound(StaticSounds.ERROR.getSound());
            }
        });

        return inventory;
    }

    /**
     * Builds the display item for a stat's global fund: its level, multiplier and progress to the next level.
     * @param stat the fund's stat
     * @param material the icon material
     * @return the fund item
     */
    private ItemStack createFundItem(PlayerDataKey<?> stat, Material material) {
        int level = GlobalFundHandler.getLevel(stat);
        double total = GlobalFundHandler.getTotalDeposited(stat);
        double progress = GlobalFundHandler.getProgressToNextLevel(stat);
        double nextLevelCost = GlobalFundHandler.SHARDS_PER_LEVEL;

        return ItemStack.builder(material)
                .customName(miniMessage.deserialize("<!italic>" + getStatTag(stat) + " <medium_gold>Global Fund"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_green><bold>FUND INFO"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Level: <white>" + level),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Multiplier: <white>" + level + "x"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_gold><bold>PROGRESS"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Progress Bar: " + getProgressBar(progress, nextLevelCost)),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Progress Amount: " + NumberFormatUtil.format(progress) + " / " + NumberFormatUtil.format(nextLevelCost)),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Total Deposited: <shard:" + total + ":none:false:true>"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to deposit <shard:100:none:false:true><gray>!")
                )
                .set(Tag.String("fund_stat"), stat.name())
                .build();
    }

    /**
     * Builds a text progress bar for a fund's progress toward its next level.
     * @param current the progress so far
     * @param max the amount needed for the next level
     * @return the progress bar string
     */
    private String getProgressBar(double current, double max) {
        int totalBars = 15;
        double percentage = current / max;
        int filledBars = (int) (percentage * totalBars);

        String symbol = "|";

        StringBuilder bar = new StringBuilder("<medium_green>");
        for (int i = 0; i < totalBars; i++) {
            if (i == filledBars) {
                bar.append("<dark_gray>");
            }
            bar.append(symbol);
        }
        return bar.toString();
    }

    /**
     * @param stat the stat
     * @return the MiniMessage tag for that stat
     */
    private String getStatTag(PlayerDataKey<?> stat) {
        if (stat == PlayerDataKey.FORTUNE) return "<fortune>";
        if (stat == PlayerDataKey.XP_YIELD) return "<xp_yield>";
        return "<gray>Stat";
    }

    /**
     * @return the info item explaining how the global fund works
     */
    private ItemStack getExplanationItem() {
        return ItemStack.builder(Material.BOOK)
                .customName(miniMessage.deserialize("<!italic><medium_green>Global Fund Explanation"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>The <medium_gold>Global Fund <gray>is a way to get <orange>Global Buffs<gray>!"),
                        miniMessage.deserialize("<!italic><gray>Levels up every <shard:1000:none:false:true> <gray>deposited!"),
                        miniMessage.deserialize("<!italic><gray>Adds a multiplier to the entire server."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click a fund below to deposit!")
                ).build();
    }
}