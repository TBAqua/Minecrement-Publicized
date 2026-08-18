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
 * Opens the stat passes store category (fortune, mining speed, XP and the rune-stat passes).
 */
public class StatPassesGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_4_ROW, "Stat Passes!");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        List<String> ownedPassesStrings = PlayerData.getData(player, PlayerDataKey.PASSES);
        List<Pass> ownedPasses = new ArrayList<>();
        for (String s : ownedPassesStrings) { ownedPasses.add(Pass.valueOf(s)); }

        boolean ownsCoinPass = ownedPasses.contains(Pass.COIN_PASS);
        boolean ownsXpPass = ownedPasses.contains(Pass.XP_PASS);
        boolean ownsFortunePass = ownedPasses.contains(Pass.FORTUNE_PASS);
        boolean ownsMiningSpeedPass = ownedPasses.contains(Pass.MINING_SPEED_PASS);
        boolean ownsWalkSpeedPass = ownedPasses.contains(Pass.WALKSPEED_PASS);
        boolean ownsTalismanLuckPass = ownedPasses.contains(Pass.TALISMAN_LUCK_PASS);
        boolean ownsAbilitySlotPass = ownedPasses.contains(Pass.ABILITY_SLOT_PASS);
        boolean ownsPickaxePowerPass = ownedPasses.contains(Pass.PICKAXE_POWER_PASS);
        boolean ownsEnchantSlotPass = ownedPasses.contains(Pass.ENCHANT_SLOT_PASS);
        boolean ownsEnchantOptionPass = ownedPasses.contains(Pass.ENCHANT_OPTION_PASS);
        boolean ownsRuneLuckPass = ownedPasses.contains(Pass.RUNE_LUCK_PASS);
        boolean ownsRuneSpeedPass = ownedPasses.contains(Pass.RUNE_SPEED_PASS);
        boolean ownsRuneBulkPass = ownedPasses.contains(Pass.RUNE_BULK_PASS);
        boolean ownsRuneClonePass = ownedPasses.contains(Pass.RUNE_CLONE_PASS);
        boolean ownsMasteryXpYieldPass = ownedPasses.contains(Pass.MASTERY_XP_YIELD_PASS);
        boolean ownsTokenYieldPass = ownedPasses.contains(Pass.TOKEN_YIELD_PASS);

        ItemStack runeLuckPass = createPassItem(Material.HEART_OF_THE_SEA, Pass.RUNE_LUCK_PASS, "rune_luck", "2x", 499, ownsRuneLuckPass);
        ItemStack runeSpeedPass = createPassItem(Material.SUGAR, Pass.RUNE_SPEED_PASS, "rune_speed", "2x", 749, ownsRuneSpeedPass);
        ItemStack runeBulkPass = createPassItem(Material.ANVIL, Pass.RUNE_BULK_PASS, "rune_bulk", "2x", 499, ownsRuneBulkPass);
        ItemStack runeClonePass = createPassItem(Material.AMETHYST_SHARD, Pass.RUNE_CLONE_PASS, "rune_clone", "2x", 999, ownsRuneClonePass);
        ItemStack coinsPass = createPassItem(Material.GOLD_INGOT, Pass.COIN_PASS, "coins", "2x", 499, ownsCoinPass);
        ItemStack xpPass = createPassItem(Material.EXPERIENCE_BOTTLE, Pass.XP_PASS, "xp", "2x", 499, ownsXpPass);
        ItemStack fortunePass = createPassItem(Material.LIME_DYE, Pass.FORTUNE_PASS, "fortune", "2x", 499, ownsFortunePass);
        ItemStack miningSpeedPass = createPassItem(Material.GOLDEN_PICKAXE, Pass.MINING_SPEED_PASS, "mining_speed", "2x", 499, ownsMiningSpeedPass);
        ItemStack walkSpeedPass = createPassItem(Material.IRON_BOOTS, Pass.WALKSPEED_PASS, "walk_speed", "1.5x", 249, ownsWalkSpeedPass);
        ItemStack talismanLuckPass = createPassItem(Material.YELLOW_DYE, Pass.TALISMAN_LUCK_PASS, "talisman_luck", "1.5x", 499, ownsTalismanLuckPass);
        ItemStack masteryXpYieldPass = createPassItem(Material.GLISTERING_MELON_SLICE, Pass.MASTERY_XP_YIELD_PASS, "mastery_xp_yield", "2x", 749, ownsMasteryXpYieldPass);
        ItemStack tokenYieldPass = createPassItem(Material.SUNFLOWER, Pass.TOKEN_YIELD_PASS, "token_yield", "2x", 749, ownsTokenYieldPass);

        ItemStack abilitySlotPass = ItemStack.builder(Material.BOOK).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Pass.ABILITY_SLOT_PASS.getDisplayName()))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Grants a permanent <ability_slots:1:add:false:true><gray>!"),
                        miniMessage.deserialize(""), miniMessage.deserialize(!ownsAbilitySlotPass ? "<!italic><medium_yellow>Click to buy for <shard:999:none:false:true><medium_purple>s<medium_yellow>!" : "<!italic><medium_green>You own this pass!")).build();

        ItemStack pickaxePowerPass = ItemStack.builder(Material.FIRE_CHARGE).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Pass.PICKAXE_POWER_PASS.getDisplayName()))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Grants a permanent <pickaxe_power:1:add:false:true><gray>!"),
                        miniMessage.deserialize(""), miniMessage.deserialize(!ownsPickaxePowerPass ? "<!italic><medium_yellow>Click to buy for <shard:749:none:false:true><medium_purple>s<medium_yellow>!" : "<!italic><medium_green>You own this pass!")).build();

        ItemStack enchantSlotPass = ItemStack.builder(Material.ENCHANTED_BOOK).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Pass.ENCHANT_SLOT_PASS.getDisplayName()))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Grants a permanent <white>+1 <enchants> <white>Slot<gray> (4 total)!"),
                        miniMessage.deserialize(""), miniMessage.deserialize(!ownsEnchantSlotPass ? "<!italic><medium_yellow>Click to buy for <shard:999:none:false:true><medium_purple>s<medium_yellow>!" : "<!italic><medium_green>You own this pass!")).build();

        ItemStack enchantOptionPass = ItemStack.builder(Material.WRITABLE_BOOK).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + Pass.ENCHANT_OPTION_PASS.getDisplayName()))
                .lore(miniMessage.deserialize(""), miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " <gray>Grants a permanent <white>+1 <enchants> <white>choice<gray> on Purify (4 total)!"),
                        miniMessage.deserialize(""), miniMessage.deserialize(!ownsEnchantOptionPass ? "<!italic><medium_yellow>Click to buy for <shard:749:none:false:true><medium_purple>s<medium_yellow>!" : "<!italic><medium_green>You own this pass!")).build();

        inventory.setItemStack(10, coinsPass);
        inventory.setItemStack(11, xpPass);
        inventory.setItemStack(12, fortunePass);
        inventory.setItemStack(13, miningSpeedPass);
        inventory.setItemStack(14, walkSpeedPass);
        inventory.setItemStack(15, talismanLuckPass);
        inventory.setItemStack(16, pickaxePowerPass);

        inventory.setItemStack(19, runeLuckPass);
        inventory.setItemStack(20, runeSpeedPass);
        inventory.setItemStack(21, runeBulkPass);
        inventory.setItemStack(22, runeClonePass);
        inventory.setItemStack(23, abilitySlotPass);
        inventory.setItemStack(24, enchantSlotPass);
        inventory.setItemStack(25, enchantOptionPass);

        inventory.setItemStack(28, masteryXpYieldPass);
        inventory.setItemStack(29, tokenYieldPass);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            ItemStack clickedItem = event.getClickedItem();

            Pass clickedPass = null;
            double cost = 0;

            if (clickedItem.equals(coinsPass)) { clickedPass = Pass.COIN_PASS; cost = 499; }
            else if (clickedItem.equals(xpPass)) { clickedPass = Pass.XP_PASS; cost = 499; }
            else if (clickedItem.equals(fortunePass)) { clickedPass = Pass.FORTUNE_PASS; cost = 499; }
            else if (clickedItem.equals(miningSpeedPass)) { clickedPass = Pass.MINING_SPEED_PASS; cost = 499; }
            else if (clickedItem.equals(walkSpeedPass)) { clickedPass = Pass.WALKSPEED_PASS; cost = 249; }
            else if (clickedItem.equals(talismanLuckPass)) { clickedPass = Pass.TALISMAN_LUCK_PASS; cost = 499; }
            else if (clickedItem.equals(abilitySlotPass)) { clickedPass = Pass.ABILITY_SLOT_PASS; cost = 999; }
            else if (clickedItem.equals(pickaxePowerPass)) { clickedPass = Pass.PICKAXE_POWER_PASS; cost = 749; }

            else if (clickedItem.equals(runeLuckPass)) { clickedPass = Pass.RUNE_LUCK_PASS; cost = 499; }
            else if (clickedItem.equals(runeSpeedPass)) { clickedPass = Pass.RUNE_SPEED_PASS; cost = 749; }
            else if (clickedItem.equals(runeBulkPass)) { clickedPass = Pass.RUNE_BULK_PASS; cost = 499; }
            else if (clickedItem.equals(runeClonePass)) { clickedPass = Pass.RUNE_CLONE_PASS; cost = 999; }
            else if (clickedItem.equals(enchantSlotPass)) { clickedPass = Pass.ENCHANT_SLOT_PASS; cost = 999; }
            else if (clickedItem.equals(enchantOptionPass)) { clickedPass = Pass.ENCHANT_OPTION_PASS; cost = 749; }
            else if (clickedItem.equals(masteryXpYieldPass)) { clickedPass = Pass.MASTERY_XP_YIELD_PASS; cost = 749; }
            else if (clickedItem.equals(tokenYieldPass)) { clickedPass = Pass.TOKEN_YIELD_PASS; cost = 749; }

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