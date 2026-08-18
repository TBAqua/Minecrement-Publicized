package net.minecrement.ui.custom;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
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
import io.github.ad417.BreakInfinity.BigDouble;
import net.minecrement.challenges.ChallengeHandler;
import net.minecrement.items.ItemCost;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.ActionBar;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.Scoreboard;
import net.minecrement.util.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Opens the gear merchant for buying the player's next gear-tier upgrades.
 */
public class GearMerchantGUI implements InventoryGUI {

    private final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Gear Merchant");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        ItemStack shopPickaxe = generateGearItem(player, PlayerDataKey.PICKAXE_TIER, "pickaxe");
        ItemStack shopHelmet = generateGearItem(player, PlayerDataKey.HELMET_TIER, "helmet");
        ItemStack shopChestplate = generateGearItem(player, PlayerDataKey.CHESTPLATE_TIER, "chestplate");
        ItemStack shopLeggings = generateGearItem(player, PlayerDataKey.LEGGINGS_TIER, "leggings");
        ItemStack shopBoots = generateGearItem(player, PlayerDataKey.BOOTS_TIER, "boots");

        inventory.setItemStack(10, shopPickaxe);
        inventory.setItemStack(12, shopHelmet);
        inventory.setItemStack(13, shopChestplate);
        inventory.setItemStack(15, shopLeggings);
        inventory.setItemStack(16, shopBoots);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            ItemStack clicked = event.getClickedItem();

            boolean isGearItem = clicked.equals(shopPickaxe) || clicked.equals(shopHelmet)
                    || clicked.equals(shopChestplate) || clicked.equals(shopLeggings) || clicked.equals(shopBoots);
            if (isGearItem && ChallengeHandler.modifierActive(player, 3)) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You cannot upgrade gear during a Tier 1 Only challenge!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            boolean isMax = (event.getClick() instanceof Click.Right);

            if (clicked.equals(shopPickaxe)) {
                if (isMax) handleMaxClick(player, PlayerDataKey.PICKAXE_TIER, "pickaxe");
                else handleClick(player, PlayerDataKey.PICKAXE_TIER, "pickaxe");
            } else if (clicked.equals(shopHelmet)) {
                if (isMax) handleMaxClick(player, PlayerDataKey.HELMET_TIER, "helmet");
                else handleClick(player, PlayerDataKey.HELMET_TIER, "helmet");
            } else if (clicked.equals(shopChestplate)) {
                if (isMax) handleMaxClick(player, PlayerDataKey.CHESTPLATE_TIER, "chestplate");
                else handleClick(player, PlayerDataKey.CHESTPLATE_TIER, "chestplate");
            } else if (clicked.equals(shopLeggings)) {
                if (isMax) handleMaxClick(player, PlayerDataKey.LEGGINGS_TIER, "leggings");
                else handleClick(player, PlayerDataKey.LEGGINGS_TIER, "leggings");
            } else if (clicked.equals(shopBoots)) {
                if (isMax) handleMaxClick(player, PlayerDataKey.BOOTS_TIER, "boots");
                else handleClick(player, PlayerDataKey.BOOTS_TIER, "boots");
            }
        });

        return inventory;
    }

    /**
     * Buys as many tiers of a gear piece as the player can currently afford.
     * @param player the buying player
     * @param gearTierKey the gear piece's tier key
     * @param type the gear type label
     */
    private void handleMaxClick(Player player, PlayerDataKey<Long> gearTierKey, String type) {
        int upgradesPerformed = 0;
        boolean possible = true;

        while (possible) {
            long gearTier = PlayerData.getData(player, gearTierKey);
            long nextGearTier = gearTier + 1;
            String nextGearID = type + "_" + nextGearTier;

            ItemStack nextGear = ItemHandler.getPhysicalItemFromString(nextGearID);
            List<ItemCost> nextGearCosts = ItemHandler.getItemCostsFromString(nextGearID);

            if (nextGear == null || nextGearCosts.isEmpty()) {
                possible = false;
                break;
            }

            for (ItemCost cost : nextGearCosts) {
                if (!canAffordCost(player, cost)) {
                    possible = false;
                    break;
                }
            }

            if (possible) {
                for (ItemCost cost : nextGearCosts) {
                    deductCost(player, cost);
                }
                PlayerData.setData(player, gearTierKey, nextGearTier);
                upgradesPerformed++;
            }
        }

        if (upgradesPerformed > 0) {
            player.sendMessage(miniMessage.deserialize("<check> <green>Upgraded " + upgradesPerformed + " tiers!"));
            player.playSound(StaticSounds.SUCCESS.getSound());

            ItemHandler.updateInventoryItems(player);
            PlayerData.updateTemporaryData(player);
            InventoryGUIHandler.openGUI(player, this);
        } else {
            player.sendMessage(miniMessage.deserialize("<x> <red>You cannot afford any upgrades!"));
            player.playSound(StaticSounds.ERROR.getSound());
        }
    }

    /**
     * Builds the display item for a gear piece: its current tier, the next tier's stats and the upgrade cost.
     * @param player the viewing player
     * @param gearTierKey the gear piece's tier key
     * @param type the gear type label
     * @return the gear item
     */
    private ItemStack generateGearItem(Player player, PlayerDataKey<Long> gearTierKey, String type) {
        long playerGearTier = PlayerData.getData(player, gearTierKey);
        String currentGearID = type + "_" + playerGearTier;
        String nextGearID = type + "_" + (playerGearTier + 1);
        ItemStack currentGear = ItemHandler.getPhysicalItemFromString(currentGearID);
        ItemStack nextGear = ItemHandler.getPhysicalItemFromString(nextGearID);

        List<Component> nextGearLore = new ArrayList<>();

        if (nextGear == null) {
            nextGear = currentGear;

            nextGearLore.clear();

            nextGearLore.addAll(nextGear.get(DataComponents.LORE));

            nextGearLore.add(miniMessage.deserialize(""));
            nextGearLore.add(miniMessage.deserialize("<!italic><medium_red>This item is maxed out!"));
        } else {

            nextGearLore.clear();

            nextGearLore.addAll(nextGear.get(DataComponents.LORE));

            List<ItemCost> nextGearCosts = ItemHandler.getItemCostsFromString(nextGearID);

            nextGearLore.add(miniMessage.deserialize(""));

            if (!nextGearCosts.isEmpty()) {
                nextGearLore.add(miniMessage.deserialize("<!italic><medium_red><bold>COSTS"));

                for (ItemCost cost : nextGearCosts) {
                    nextGearLore.add(miniMessage.deserialize("<!italic><" + cost.currency() + ":" + cost.value() + ":none:false:true>"));
                }

                nextGearLore.add(miniMessage.deserialize(""));
            }

            nextGearLore.add(miniMessage.deserialize("<!italic><medium_yellow>Left Click to purchase!"));
            nextGearLore.add(miniMessage.deserialize("<!italic><medium_yellow>Right Click to purchase max!"));
        }

        return nextGear.withLore(nextGearLore);
    }

    @SuppressWarnings("unchecked")
    /**
     * @param player the player
     * @param cost the cost to check
     * @return whether the player can afford the cost
     */
    private boolean canAffordCost(Player player, ItemCost cost) {
        Object val = PlayerData.getData(player, cost.currency());
        if (val instanceof BigDouble bd) return bd.gte(cost.value());
        return ((Number) val).doubleValue() >= cost.value();
    }

    @SuppressWarnings("unchecked")
    /**
     * Deducts a cost from the player's balance.
     * @param player the player
     * @param cost the cost to deduct
     */
    private void deductCost(Player player, ItemCost cost) {
        PlayerDataKey<Object> key = (PlayerDataKey<Object>) cost.currency();
        Object val = PlayerData.getData(player, key);
        if (val instanceof BigDouble bd) {
            PlayerData.setData(player, key, bd.sub(cost.value()));
        } else {
            PlayerData.setData(player, key, ((Number) val).doubleValue() - cost.value());
        }
    }

    /**
     * Buys a single tier upgrade of a gear piece if the player can afford it.
     * @param player the buying player
     * @param gearTierKey the gear piece's tier key
     * @param type the gear type label
     */
    private void handleClick(Player player, PlayerDataKey<Long> gearTierKey, String type) {
        long gearTier = PlayerData.getData(player, gearTierKey);
        long nextGearTier = gearTier + 1;
        String nextGearID = type + "_" + nextGearTier;
        ItemStack nextGear = ItemHandler.getPhysicalItemFromString(nextGearID);
        if (nextGear == null) {
            player.sendMessage(miniMessage.deserialize("<x> <red>This item is maxed out!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        List<ItemCost> nextGearCosts = ItemHandler.getItemCostsFromString(nextGearID);

        if (nextGearCosts.isEmpty()) {
            player.sendMessage(miniMessage.deserialize("<x> <red>This item is maxed out!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        boolean canAfford = true;

        for (ItemCost cost : nextGearCosts) {
            if (!canAffordCost(player, cost)) {
                canAfford = false;
                player.sendMessage(miniMessage.deserialize("<x> <red>You cannot afford this item!"));
                player.playSound(StaticSounds.ERROR.getSound());
                break;
            }
        }

        if (canAfford) {
            for (ItemCost cost : nextGearCosts) {
                deductCost(player, cost);
            }

            player.sendMessage(miniMessage.deserialize("<check> <green>Purchase successful!"));
            player.playSound(StaticSounds.SUCCESS.getSound());

            PlayerData.setData(player, gearTierKey, gearTier + 1);

            ItemHandler.updateInventoryItems(player);
            PlayerData.updateTemporaryData(player);
            InventoryGUIHandler.openGUI(player, this);
        }
    }

}