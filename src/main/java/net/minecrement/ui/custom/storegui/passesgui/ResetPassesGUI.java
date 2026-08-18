package net.minecrement.ui.custom.storegui.passesgui;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.Pass;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Opens the reset-layer passes store category (rebirth/prestige/ascension/transcension passes).
 */
public class ResetPassesGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Reset Passes!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        List<String> ownedPassesStrings = PlayerData.getData(player, PlayerDataKey.PASSES);
        List<Pass> ownedPasses = new ArrayList<>();
        for (String s : ownedPassesStrings) { ownedPasses.add(Pass.valueOf(s)); }

        boolean ownsRebirthPass = ownedPasses.contains(Pass.REBIRTH_PASS);
        boolean ownsPrestigePass = ownedPasses.contains(Pass.PRESTIGE_PASS);
        boolean ownsTranscensionPass = ownedPasses.contains(Pass.TRANSCENSION_PASS);
        boolean ownsAscensionPass = ownedPasses.contains(Pass.ASCENSION_PASS);
        boolean ownsSingularityBonusPass = ownedPasses.contains(Pass.SINGULARITY_BONUS_PASS);
        boolean ownsPurificationPass = ownedPasses.contains(Pass.PURIFICATION_PASS);

        ItemStack rebirthsPass = createPassItem(Material.NETHER_WART, Pass.REBIRTH_PASS, "rebirth", "2x", 499, ownsRebirthPass);
        ItemStack prestigePass = createPassItem(Material.PURPLE_CANDLE, Pass.PRESTIGE_PASS, "prestige", "1.5x", 749, ownsPrestigePass);

        ItemStack transcensionPass = createPassItem(Material.CYAN_DYE, Pass.TRANSCENSION_PASS, "transcension", "1.5x", 500, ownsTranscensionPass);
        ItemStack ascensionPass = createPassItem(Material.BLUE_DYE, Pass.ASCENSION_PASS, "ascension", "1.5x", 500, ownsAscensionPass);

        ItemStack singularityBonusPass = ItemStack.builder(Material.NETHER_STAR).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Pass.SINGULARITY_BONUS_PASS.getDisplayName()))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Doubles the <singularity> <gray>you gain from each reset!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(!ownsSingularityBonusPass ? "<!italic><medium_yellow>Click to buy for <shard:499:none:false:true><medium_purple>s<medium_yellow>!" : "<!italic><medium_green>You own this pass!")
                ).build();

        ItemStack purificationPass = ItemStack.builder(Material.POTION).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Pass.PURIFICATION_PASS.getDisplayName()))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Doubles the <purification> <gray>you gain from each Purify!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(!ownsPurificationPass ? "<!italic><medium_yellow>Click to buy for <shard:499:none:false:true><medium_purple>s<medium_yellow>!" : "<!italic><medium_green>You own this pass!")
                ).build();

        inventory.setItemStack(10, rebirthsPass);
        inventory.setItemStack(11, prestigePass);
        inventory.setItemStack(12, ascensionPass);
        inventory.setItemStack(13, transcensionPass);
        inventory.setItemStack(14, singularityBonusPass);
        inventory.setItemStack(15, purificationPass);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            ItemStack clickedItem = event.getClickedItem();

            Pass clickedPass = null;
            double cost = 0;

            if (clickedItem.equals(rebirthsPass)) { clickedPass = Pass.REBIRTH_PASS; cost = 499; }
            else if (clickedItem.equals(prestigePass)) { clickedPass = Pass.PRESTIGE_PASS; cost = 749; }

            else if (clickedItem.equals(transcensionPass)) { clickedPass = Pass.TRANSCENSION_PASS; cost = 500; }
            else if (clickedItem.equals(ascensionPass)) { clickedPass = Pass.ASCENSION_PASS; cost = 500; }
            else if (clickedItem.equals(singularityBonusPass)) { clickedPass = Pass.SINGULARITY_BONUS_PASS; cost = 499; }
            else if (clickedItem.equals(purificationPass)) { clickedPass = Pass.PURIFICATION_PASS; cost = 499; }

            if (clickedPass == null) return;

            if (ownedPasses.contains(clickedPass)) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You already own this pass!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            double ownedShards = PlayerData.getData(player, PlayerDataKey.SHARD);
            if (ownedShards < cost) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You don't have enough shards!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            player.closeInventory();
            List<String> updatedPasses = new ArrayList<>(ownedPassesStrings);
            updatedPasses.add(clickedPass.name());

            PlayerData.setData(player, PlayerDataKey.SHARD, ownedShards - cost);
            PlayerData.setData(player, PlayerDataKey.PASSES, updatedPasses);

            player.sendMessage(miniMessage.deserialize("<check> <green>You have purchased the " + clickedPass.getDisplayName() + "!"));

            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                onlinePlayer.sendMessage(miniMessage.deserialize(""));
                onlinePlayer.sendMessage(miniMessage.deserialize(rank.getDisplayName() + " " + player.getUsername() + " <gray>has purchased the " + clickedPass.getDisplayName() + "<gray>!"));
                onlinePlayer.sendMessage(miniMessage.deserialize(""));
                onlinePlayer.playSound(StaticSounds.LEVEL_UP.getSound());
            }

            PlayerData.updateTemporaryData(player);
            player.playSound(StaticSounds.SUCCESS.getSound());
        });

        return inventory;
    }

    /**
     * Builds the display item for a pass: its name, multiplier, cost and owned status.
     * @param material the icon material
     * @param pass the pass
     * @param tag the stat tag shown
     * @param mult the multiplier text
     * @param cost the shard cost
     * @param owned whether the player owns it
     * @return the pass item
     */
    private ItemStack createPassItem(Material material, Pass pass, String tag, String mult, int cost, boolean owned) {
        return ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + pass.getDisplayName()))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Grants a permanent <white>" + mult + " <" + tag + "> <white>Multiplier<gray>!"),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize(!owned ?
                                "<!italic><medium_yellow>Click to buy for <shard:" + cost + ":none:false:true><medium_purple>s<medium_yellow>!" :
                                "<!italic><medium_green>You own this pass!"
                        )
                )
                .build();
    }
}