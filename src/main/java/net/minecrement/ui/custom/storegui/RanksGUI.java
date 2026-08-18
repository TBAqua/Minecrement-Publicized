package net.minecrement.ui.custom.storegui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.util.TabUtils;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;

import java.util.Set;

/**
 * Opens the ranks store, where players can view and purchase donor ranks.
 */
public class RanksGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {

        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Store!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        Rank currentRank = PlayerData.getData(player, PlayerDataKey.RANK);
        double currentRankWeight = currentRank.getWeight();

        double discount = switch (currentRank) {
            case Rank.VIP -> 499;
            case Rank.MVP -> 999;
            case Rank.ELITE -> 1999;
            default -> 0;
        };

        double costDisplay = 499 - discount;

        ItemStack vipItem = ItemStack.builder(Material.EMERALD)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Rank.VIP.getDisplayName() + "<!italic><bold> RANK"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.5x <coins> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.5x <xp> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.25x <fortune> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.25x <mining_speed> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.5x <rebirth> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.25x <prestige> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.1x <talisman_luck> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/gear <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/rebirth <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " " + Rank.VIP.getDisplayName() + "<!italic> <white>Prefix"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(formatPriceLine(499, discount, currentRankWeight, 20))
                )
                .build();

        costDisplay = 999 - discount;

        ItemStack mvpItem = ItemStack.builder(Material.DIAMOND)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Rank.MVP.getDisplayName() + "<!italic><bold> RANK"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>2x <coins> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>2x <xp> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.5x <fortune> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.5x <mining_speed> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>2x <rebirth> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.5x <prestige> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.25x <talisman_luck> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/gear <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/rebirth <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/prestige <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/ascension <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " " + Rank.MVP.getDisplayName() + "<!italic> <white>Prefix"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(formatPriceLine(999, discount, currentRankWeight, 30))
                )
                .build();

        costDisplay = 1999 - discount;

        ItemStack eliteItem = ItemStack.builder(Material.AMETHYST_SHARD)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Rank.ELITE.getDisplayName() + "<!italic><bold> RANK"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <coins> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <xp> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <fortune> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <rebirth> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <prestige> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <ascension> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <transcension> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.075 <mining_speed> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.075 <singularity> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.05 <rune_luck> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.05 <rune_bulk> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>1.5x <talisman_luck> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/gear <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/rebirth <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/prestige <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/ascension <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/transcension <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/singularity <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " " + Rank.ELITE.getDisplayName() + "<!italic> <white>Prefix"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(formatPriceLine(1999, discount, currentRankWeight, 40))
                )
                .build();

        costDisplay = 3999 - discount;

        ItemStack godlyItem = ItemStack.builder(Material.NETHER_STAR)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Rank.GODLY.getDisplayName() + "<!italic><bold> RANK"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.15 <coins> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.15 <xp> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.15 <fortune> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.15 <rebirth> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.15 <prestige> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.15 <ascension> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.15 <transcension> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.1 <mining_speed> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.075 <singularity> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.075 <rune_luck> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>^1.075 <rune_bulk> <white>Exponent"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>2x <talisman_luck> <white>Multiplier"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/gear <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/rebirth <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/prestige <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/ascension <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/transcension <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <white>/singularity <gray>immediately unlocked!"),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " " + Rank.GODLY.getDisplayName() + "<!italic> <white>Prefix"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(formatPriceLine(3999, discount, currentRankWeight, 50))
                )
                .build();

        inventory.setItemStack(10, vipItem);
        inventory.setItemStack(12, mvpItem);
        inventory.setItemStack(14, eliteItem);
        inventory.setItemStack(16, godlyItem);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            ItemStack clickedItem = event.getClickedItem();

            Rank clickedRank;
            double cost;

            if (clickedItem.equals(vipItem)) {
                clickedRank = Rank.VIP;
                cost = 499;
            } else if (clickedItem.equals(mvpItem)) {
                clickedRank = Rank.MVP;
                cost = 999;
            } else if (clickedItem.equals(eliteItem)) {
                clickedRank = Rank.ELITE;
                cost = 1999;
            } else if (clickedItem.equals(godlyItem)) {
                clickedRank = Rank.GODLY;
                cost = 3999;
            } else return;

            cost -= discount;

            double clickedRankWeight = clickedRank.getWeight();

            double ownedShards = PlayerData.getData(player, PlayerDataKey.SHARD);

            if (clickedRankWeight <= currentRankWeight) {
                player.sendMessage(miniMessage.deserialize(
                        "<x> <red>You already own this or a better rank!"
                ));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            if (ownedShards < cost) {
                player.sendMessage(miniMessage.deserialize(
                        "<x> <red>You don't have enough shards! Buy more <medium_yellow><bold><click:open_url:'https://minecrement.tebex.io'>HERE</click><reset><red>!"
                ));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            player.closeInventory();

            PlayerData.setData(player, PlayerDataKey.RANK, clickedRank);
            PlayerData.setData(player, PlayerDataKey.SHARD, ownedShards - cost);

            player.playSound(StaticSounds.SUCCESS.getSound());

            for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                onlinePlayer.sendMessage(miniMessage.deserialize(""));
                onlinePlayer.sendMessage(miniMessage.deserialize(
                        currentRank.getDisplayName() + " " + player.getUsername() +
                                " <gray>has purchased " + clickedRank.getDisplayName() + "<gray>!"
                        )
                );
                onlinePlayer.sendMessage(miniMessage.deserialize(""));
                onlinePlayer.playSound(StaticSounds.LEVEL_UP.getSound());
            }

            player.playSound(StaticSounds.SUCCESS.getSound());
            player.sendMessage(miniMessage.deserialize(
                    "<check> <green>You have purchased " + clickedRank.getDisplayName() + "!"
            ));

        });

        return inventory;
    }

    /**
     * Formats a rank's price line, showing the discounted price and whether the player already has an equal-or-higher rank.
     * @param original the original price
     * @param discount the discounted price
     * @param currentRankWeight the player's current rank weight
     * @param requiredWeight the rank's weight
     * @return the formatted price line
     */
    private String formatPriceLine(double original, double discount, double currentRankWeight, double requiredWeight) {
        if (currentRankWeight >= requiredWeight) {
            return "<!italic><medium_green>You own this or a better rank!";
        }

        double finalCost = original - discount;

        if (discount > 0) {
            return "<!italic><medium_yellow>Click to buy for <medium_purple><st>" + (int) original + "</st> " +
                    "<shard:" + finalCost + ":none:false:true><medium_purple>s<medium_yellow>!";
        }

        return "<!italic><medium_yellow>Click to buy for <shard:" + finalCost + ":none:false:true><medium_purple>s<medium_yellow>!";
    }

}
