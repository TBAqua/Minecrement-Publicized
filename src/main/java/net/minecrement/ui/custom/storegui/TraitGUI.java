package net.minecrement.ui.custom.storegui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Trait;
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
 * Opens the Traits menu for viewing and rolling the player's trait.
 */
public class TraitGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final int ROLL_COST = 10;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {

        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Traits");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .build());
        }

        Trait currentTrait = PlayerData.getData(player, PlayerDataKey.TRAIT);
        double shards = PlayerData.getData(player, PlayerDataKey.SHARD);

        ItemStack currentTraitItem = buildCurrentTraitItem(currentTrait);
        long rollCount = PlayerData.getData(player, PlayerDataKey.TRAIT_ROLLS);
        ItemStack rollItem = buildRollItem(shards, currentTrait, rollCount);
        ItemStack infoItem = buildInfoItem();

        inventory.setItemStack(11, currentTraitItem);
        inventory.setItemStack(13, rollItem);
        inventory.setItemStack(15, infoItem);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            if (event.getSlot() != 13) return;

            Trait trait = PlayerData.getData(player, PlayerDataKey.TRAIT);
            if (trait.getNext() == null) return;

            double currentShards = PlayerData.getData(player, PlayerDataKey.SHARD);
            if (currentShards < ROLL_COST) {
                player.sendMessage(miniMessage.deserialize(
                        "<x> <red>You don't have enough shards! You need <shard:" + ROLL_COST + ":none:false:true><medium_purple>s<red>."
                ));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            PlayerData.setData(player, PlayerDataKey.SHARD, currentShards - ROLL_COST);

            long totalRolls = PlayerData.getData(player, PlayerDataKey.TRAIT_ROLLS) + 1;
            PlayerData.setData(player, PlayerDataKey.TRAIT_ROLLS, totalRolls);

            Trait rolled = Trait.rollFrom(trait);
            boolean pity = totalRolls >= 300 && rolled != Trait.S_PLUS;
            if (pity) rolled = Trait.S_PLUS;

            PlayerData.setData(player, PlayerDataKey.TRAIT, rolled);
            PlayerData.updateTemporaryData(player);

            player.playSound(StaticSounds.SUCCESS.getSound());
            player.sendMessage(miniMessage.deserialize(
                    "<check> <gray>You rolled a trait: " + rolled.getColorTag() + "<bold>" + rolled.getDisplayName()
                            + "<reset><gray>!" + (pity ? " <dark_gray>(PITY)" : "")
            ));

            if (rolled == Trait.S_PLUS) {
                String suffix = pity ? " <dark_gray>(PITY)" : " <gray>(" + totalRolls + " rolls)";
                for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                    online.sendMessage(miniMessage.deserialize(""));
                    online.sendMessage(miniMessage.deserialize(
                            "<full_red>★ <white>" + player.getUsername() + " <gray>rolled an <full_red><bold>S+</bold></full_red> <gray>trait!" + suffix
                    ));
                    online.sendMessage(miniMessage.deserialize(""));
                    online.playSound(StaticSounds.LEVEL_UP.getSound());
                }
            }

            double updatedShards = PlayerData.getData(player, PlayerDataKey.SHARD);
            Trait newTrait = PlayerData.getData(player, PlayerDataKey.TRAIT);
            long updatedRolls = PlayerData.getData(player, PlayerDataKey.TRAIT_ROLLS);
            inventory.setItemStack(11, buildCurrentTraitItem(newTrait));
            inventory.setItemStack(13, buildRollItem(updatedShards, newTrait, updatedRolls));
        });

        return inventory;
    }

    /**
     * Builds the item showing the player's current trait and its bonuses.
     * @param trait the player's current trait
     * @return the current-trait item
     */
    private static ItemStack buildCurrentTraitItem(Trait trait) {
        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><gray>Your current trait."));
        lore.add(miniMessage.deserialize(""));
        addTraitBonusLore(lore, trait);
        return ItemStack.builder(trait.getMaterial())
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><white>Current Trait: " + trait.getColorTag() + "<bold>" + trait.getDisplayName()))
                .lore(lore)
                .build();
    }

    /**
     * Builds the roll item showing the next roll's cost, odds and the player's roll count.
     * @param shards the player's shard balance
     * @param currentTrait the player's current trait
     * @param rollCount how many times the player has rolled
     * @return the roll item
     */
    private static ItemStack buildRollItem(double shards, Trait currentTrait, long rollCount) {
        Trait next = currentTrait.getNext();
        if (next == null) {
            return ItemStack.builder(Material.BARRIER)
                    .hideExtraTooltip()
                    .customName(miniMessage.deserialize("<!italic><gray>Max Trait Reached!"))
                    .lore(
                            miniMessage.deserialize(""),
                            miniMessage.deserialize("<!italic><gray>You already have the best trait.")
                    )
                    .build();
        }
        boolean canAfford = shards >= ROLL_COST;
        String affordColor = canAfford ? "<medium_yellow>" : "<red>";
        String chanceColor = currentTrait == Trait.NONE ? "<medium_green>" : "<medium_gold>";
        long pityRemaining = Math.max(0, 300 - rollCount);
        String pityColor = rollCount >= 250 ? "<full_red>" : rollCount >= 150 ? "<medium_gold>" : "<gray>";
        return ItemStack.builder(Material.AMETHYST_SHARD)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>ROLL TRAIT"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Rolling for: " + next.getColorTag() + "<bold>" + next.getDisplayName()),
                        miniMessage.deserialize("<!italic><gray>Chance to advance: " + chanceColor + currentTrait.getAdvanceChanceDisplay()),
                        miniMessage.deserialize("<!italic><gray>Your trait cannot go below " + currentTrait.getColorTag() + currentTrait.getDisplayName() + "<gray>."),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Pity: " + pityColor + rollCount + "<gray>/300" + (pityRemaining == 0 ? " <full_red>(ACTIVE)" : "")),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic>" + affordColor + "Cost: <shard:" + ROLL_COST + ":none:false:true><medium_purple>s")
                )
                .build();
    }

    /**
     * @return the info item explaining how trait rolling works
     */
    private static ItemStack buildInfoItem() {
        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><white>Trait Chances & Bonuses:"));
        lore.add(miniMessage.deserialize(""));

        for (Trait t : Trait.values()) {
            String line = "<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " "
                    + t.getColorTag() + t.getDisplayName()
                    + " <gray>(" + t.getChanceDisplay() + " | " + t.getOddsDisplay() + ")";
            lore.add(miniMessage.deserialize(line));
            addTraitBonusLore(lore, t);
            lore.add(miniMessage.deserialize(""));
        }

        return ItemStack.builder(Material.BOOK)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_gold><bold>TRAIT INFO"))
                .lore(lore)
                .build();
    }

    /**
     * Appends a trait's bonus lines to a lore list.
     * @param lore the lore list to append to
     * @param t the trait whose bonuses are described
     */
    private static void addTraitBonusLore(List<Component> lore, Trait t) {
        String sym = "<dark_gray>   " + StaticSymbols.DIAMOND.getSymbol() + " ";
        if (t == Trait.NONE) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<gray>No bonuses"));
            return;
        }
        if (t.getFortuneExponent() != 1.0) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<white>^" + t.getFortuneExponent() + " <fortune> <white>Exponent"));
        } else if (t.getFortuneMultiplier() != 1.0) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<white>" + t.getFortuneMultiplier() + "x <fortune> <white>Multiplier"));
        }
        if (t.getXpYieldMultiplier() != 1.0) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<white>" + t.getXpYieldMultiplier() + "x <xp_yield> <white>Multiplier"));
        }
        if (t.getRuneLuckMultiplier() != 1.0) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<white>" + t.getRuneLuckMultiplier() + "x <rune_luck> <white>Multiplier"));
        }
        if (t.getRuneBulkMultiplier() != 1.0) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<white>" + t.getRuneBulkMultiplier() + "x <rune_bulk> <white>Multiplier"));
        }
        if (t.getRuneCloneAdd() != 0) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<white>+" + t.getRuneCloneAdd() + " <rune_clone>"));
        }
        if (t.getTalismanLuckAdd() != 0) {
            lore.add(miniMessage.deserialize("<!italic>" + sym + "<white>+" + t.getTalismanLuckAdd() + " <talisman_luck>"));
        }
    }
}
