package net.minecrement.ui.custom.singularity.tree;

import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;

/**
 * The second "up" section of the Singularity tree, opened from
 * {@link net.minecrement.ui.custom.singularity.MainTree}. Lays its nodes into a 5×5 grid and, in
 * permanence mode, shows each node's permanence status; clicking a node buys or permanents it and
 * reopens the section.
 */
public class UpTwo implements InventoryGUI {

    private final boolean permanence;
    /** Opens the section in Singularity (buy) mode. */
    public UpTwo() { this(false); }
    /**
     * @param permanence {@code true} for Permanence mode, {@code false} for buying
     */
    public UpTwo(boolean permanence) { this.permanence = permanence; }

    /**
     * Builds and opens this section's menu, wiring clicks to buy/permanence its nodes.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Up (2)");
        UpgradeHelper.setupInventory(inventory);

        var black = UpgradeHelper.pane(Material.BLACK_STAINED_GLASS_PANE);

        inventory.setItemStack(5,  UpgradeHelper.createUpgradeItem(player, TreeUpgrade.CHAINS_OF_INFINITY));
        inventory.setItemStack(12, UpgradeHelper.createUpgradeItem(player, TreeUpgrade.ETERNAL_RUNE_CLONE));
        inventory.setItemStack(14, black);
        inventory.setItemStack(15, UpgradeHelper.createUpgradeItem(player, TreeUpgrade.SOUL_BOUND_PACT));
        inventory.setItemStack(21, black);
        inventory.setItemStack(23, black);
        inventory.setItemStack(30, UpgradeHelper.createUpgradeItem(player, TreeUpgrade.ETERNAL_RUNE_LUCK));
        inventory.setItemStack(32, black);
        inventory.setItemStack(33, UpgradeHelper.createUpgradeItem(player, TreeUpgrade.HYPERDRIVE_RUNES));
        inventory.setItemStack(39, black);
        inventory.setItemStack(42, black);

        if (permanence) UpgradeHelper.applyPermanenceView(inventory, player);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            String name = event.getClickedItem().getTag(Tag.String("name"));
            if (name == null) return;
            TreeUpgrade upgrade;
            try { upgrade = TreeUpgrade.valueOf(name); } catch (IllegalArgumentException e) { return; }
            boolean ok = permanence ? UpgradeHelper.tryPermanenceUpgrade(player, upgrade) : UpgradeHelper.tryBuyUpgrade(player, upgrade);
            if (ok) {
                InventoryGUIHandler.openGUI(player, new UpTwo(permanence));
            }
        });

        return inventory;
    }
}
