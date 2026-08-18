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
 * The second "down" section of the Singularity tree, opened from
 * {@link net.minecrement.ui.custom.singularity.MainTree}. Lays its nodes into a 5×5 grid and, in
 * permanence mode, shows each node's permanence status; clicking a node buys or permanents it and
 * reopens the section.
 */
public class DownTwo implements InventoryGUI {

    private final boolean permanence;
    /** Opens the section in Singularity (buy) mode. */
    public DownTwo() { this(false); }
    /**
     * @param permanence {@code true} for Permanence mode, {@code false} for buying
     */
    public DownTwo(boolean permanence) { this.permanence = permanence; }

    /**
     * Builds and opens this section's menu, wiring clicks to buy/permanence its nodes.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_5_ROW, "Down (2)");
        UpgradeHelper.setupInventory(inventory);

        var black = UpgradeHelper.pane(Material.BLACK_STAINED_GLASS_PANE);

        inventory.setItemStack(2,  UpgradeHelper.createUpgradeItem(player, TreeUpgrade.YOU_ALL_WANTED_THIS));
        inventory.setItemStack(4,  black);
        inventory.setItemStack(6,  black);
        inventory.setItemStack(13, black);
        inventory.setItemStack(15, UpgradeHelper.createUpgradeItem(player, TreeUpgrade.ULTRA_SOUL_TRANSFER));
        inventory.setItemStack(20, black);
        inventory.setItemStack(21, black);
        inventory.setItemStack(22, black);
        inventory.setItemStack(29, black);
        inventory.setItemStack(31, black);
        inventory.setItemStack(38, UpgradeHelper.createUpgradeItem(player, TreeUpgrade.SCORE_PERSISTANCE));
        inventory.setItemStack(40, UpgradeHelper.createUpgradeItem(player, TreeUpgrade.ULTIMATE_AUTOMATIC_RESETS));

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
                InventoryGUIHandler.openGUI(player, new DownTwo(permanence));
            }
        });

        return inventory;
    }
}
