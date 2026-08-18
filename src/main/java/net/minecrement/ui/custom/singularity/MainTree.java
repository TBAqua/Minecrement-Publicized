package net.minecrement.ui.custom.singularity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.singularity.tree.*;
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

import java.util.Set;

import static net.minecrement.playerdata.TreeUpgrade.*;
import static net.minecrement.ui.custom.singularity.tree.UpgradeHelper.upgradeTag;

/**
 * The hub menu for the Singularity tree (and its Permanence-mode twin). It renders the eight
 * directional sub-tree sections plus the centre as pottery-sherd "pixel art" — each glyph coloured by
 * the player's ownership of the node it represents — alongside a full tree-map overview, and (in
 * Singularity mode only) a Buy Max button. Clicking a section opens that section's detail menu.
 */
public class MainTree implements InventoryGUI {

    private static final MiniMessage mm = CustomMiniMessage.INSTANCE;

    private final boolean permanence;

    /** Opens the menu in Singularity (buy) mode. */
    public MainTree() { this(false); }

    /**
     * @param permanence {@code true} for Permanence mode (permanenting nodes), {@code false} for buying
     */
    public MainTree(boolean permanence) { this.permanence = permanence; }

    /**
     * Builds and opens the tree hub: fills the background, computes each node's ownership tag, lays out
     * the section "pixel art" items and the tree-map overview, adds the Buy Max button in Singularity
     * mode, and wires clicks to open the matching section menu (or run Buy Max).
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, permanence ? "Permanence Tree" : "Singularity Tree");

        int size = inventory.getInnerSize();
        for (int i = 0; i < size; i++) {
            Material mat = i >= 45 ? Material.BLACK_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            inventory.setItemStack(i, ItemStack.builder(mat)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .customName(Component.empty())
                    .build());
        }

        String e = "<e>", c = "<c>";
        String u1  = upgradeTag(player, UNLOCK_SINGULARITY_TREE);
        String u2  = upgradeTag(player, MODERATE_SOUL_TRANSFER);
        String u3  = upgradeTag(player, LUCKY_MINING);
        String u4  = upgradeTag(player, ECHOES_OF_SECRETS);
        String u5  = upgradeTag(player, LUCKY_RESETTING);
        String u6  = upgradeTag(player, OVERTUNED_RUNES);
        String u7  = upgradeTag(player, EMPOWERED_ABILITIES);
        String u8  = upgradeTag(player, RUNE_SYNERGISM);
        String u9  = upgradeTag(player, ETERNAL_RUNE_BULK);
        String u10 = upgradeTag(player, ETERNAL_RUNE_LUCK);
        String u11 = upgradeTag(player, ETERNAL_RUNE_CLONE);
        String u12 = upgradeTag(player, ETERNAL_RUNE_SPEED);
        String u13 = upgradeTag(player, HYPERDRIVE_RUNES);
        String u14 = upgradeTag(player, SOUL_BOUND_PACT);
        String u15 = upgradeTag(player, CHAINS_OF_INFINITY);
        String u16 = upgradeTag(player, HEART_OF_FLESH);
        String u17 = upgradeTag(player, HEART_OF_GOLD);
        String u18 = upgradeTag(player, HEART_OF_STARS);
        String u19 = upgradeTag(player, HEART_OF_UNIVERSES);
        String u20 = upgradeTag(player, HEART_OF_EXISTENCE);
        String u21 = upgradeTag(player, EMPOWERED_RESETS);
        String u22 = upgradeTag(player, RESET_SYNERGISM);
        String u23 = upgradeTag(player, ULTIMATE_DEDUCTION);
        String u24 = upgradeTag(player, AUTO_TRANSCENDANCE);
        String u25 = upgradeTag(player, TRANSCENDING_SYNERGISM);
        String u26 = upgradeTag(player, SOUL_BOUND_PRESTIGE);
        String u27 = upgradeTag(player, SOUL_BOUND_ASCENSION);
        String u28 = upgradeTag(player, SOUL_BOUND_TRANSCENSION);
        String u29 = upgradeTag(player, ADVANCED_SOUL_TRANSFER);
        String u30 = upgradeTag(player, TROPHY_FACTORY);
        String u31 = upgradeTag(player, SOUL_BOUND_AUTO_MINE);
        String u32 = upgradeTag(player, YOU_ALL_WANTED_THIS);
        String u33 = upgradeTag(player, SUPER_SOUL_TRANSFER);
        String u34 = upgradeTag(player, SUPERB_NODE_BINDING);
        String u35 = upgradeTag(player, ETERNAL_TALISMANS);
        String u36 = upgradeTag(player, ULTRA_SOUL_TRANSFER);
        String u37 = upgradeTag(player, ULTIMATE_AUTOMATIC_RESETS);
        String u38 = upgradeTag(player, SCORE_PERSISTANCE);
        String u39 = upgradeTag(player, EMPOWERED_RICHES);
        String u40 = upgradeTag(player, OVERKILL_SWINGS);
        String u41 = upgradeTag(player, TREASURE_HUNTER);
        String u42 = upgradeTag(player, OVERDRIVE_XP);
        String u43 = upgradeTag(player, DUPLICITY);
        String u44 = upgradeTag(player, ULTRASONIC_BREAKING);
        String u45 = upgradeTag(player, ABSOLUTE_FORTUNE);
        String u46 = upgradeTag(player, ABSOLUTE_YIELD);
        String u47 = upgradeTag(player, OVERSEER);
        String u48 = upgradeTag(player, SINGULARITY_RESONANCE);

        ItemStack up2 = ItemStack.builder(Material.FLOW_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>UP-2<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + e+e+e+u15+e),
                        mm.deserialize("<!italic>" + e+u11+e+c+u14),
                        mm.deserialize("<!italic>" + e+c+e+c+e),
                        mm.deserialize("<!italic>" + e+u10+e+c+u13),
                        mm.deserialize("<!italic>" + e+c+e+e+c)
                )
                .build();

        ItemStack up1 = ItemStack.builder(Material.FLOW_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>UP-1<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + e+u9+e+u12+c),
                        mm.deserialize("<!italic>" + e+c+e+c+e),
                        mm.deserialize("<!italic>" + u8+c+e+c+u7),
                        mm.deserialize("<!italic>" + e+c+u6+c+e),
                        mm.deserialize("<!italic>" + e+e+c+e+e)
                )
                .build();

        ItemStack left2 = ItemStack.builder(Material.MINER_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>LEFT-2<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + e+e+e+u44+c),
                        mm.deserialize("<!italic>" + u47+c+c+c+e),
                        mm.deserialize("<!italic>" + e+c+e+u45+e),
                        mm.deserialize("<!italic>" + e+u46+e+e+e),
                        mm.deserialize("<!italic>" + e+e+e+e+e)
                )
                .build();

        ItemStack left1 = ItemStack.builder(Material.MINER_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>LEFT-1<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + u43+e+c+c+u39),
                        mm.deserialize("<!italic>" + c+e+u40+e+c),
                        mm.deserialize("<!italic>" + c+e+c+e+c),
                        mm.deserialize("<!italic>" + u42+e+c+e+e),
                        mm.deserialize("<!italic>" + c+c+u41+e+e)
                )
                .build();

        ItemStack down1 = ItemStack.builder(Material.BURN_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>DOWN-1<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + e+e+c+e+e),
                        mm.deserialize("<!italic>" + u30+c+u29+e+e),
                        mm.deserialize("<!italic>" + c+e+e+e+u35),
                        mm.deserialize("<!italic>" + u31+e+e+e+c),
                        mm.deserialize("<!italic>" + c+c+u33+c+u34)
                )
                .build();

        ItemStack down2 = ItemStack.builder(Material.BURN_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>DOWN-2<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + u32+e+c+e+c),
                        mm.deserialize("<!italic>" + e+e+c+e+u36),
                        mm.deserialize("<!italic>" + c+c+c+e+e),
                        mm.deserialize("<!italic>" + c+e+c+e+e),
                        mm.deserialize("<!italic>" + u38+e+u37+e+e)
                )
                .build();

        ItemStack right1 = ItemStack.builder(Material.HEARTBREAK_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>RIGHT-1<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + e+u17+c+u18+c),
                        mm.deserialize("<!italic>" + e+c+e+e+e),
                        mm.deserialize("<!italic>" + c+u16+c+u24+c),
                        mm.deserialize("<!italic>" + e+c+e+e+e),
                        mm.deserialize("<!italic>" + e+u23+e+e+e)
                )
                .build();

        ItemStack right2 = ItemStack.builder(Material.HEARTBREAK_POTTERY_SHERD)
                .customName(mm.deserialize("<!italic><medium_green><bold>RIGHT-2<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + u19+c+u20+c+u21),
                        mm.deserialize("<!italic>" + e+e+e+e+c),
                        mm.deserialize("<!italic>" + u25+c+u48+e+u22),
                        mm.deserialize("<!italic>" + c+e+e+e+e),
                        mm.deserialize("<!italic>" + u26+c+u27+c+u28)
                )
                .build();

        ItemStack center = ItemStack.builder(Material.NETHER_STAR)
                .customName(mm.deserialize("<!italic><medium_green><bold>CENTER<reset>"))
                .lore(
                        mm.deserialize("<!italic>" + e+e+u4+e+e),
                        mm.deserialize("<!italic>" + e+e+c+e+e),
                        mm.deserialize("<!italic>" + u3+c+u1+c+u5),
                        mm.deserialize("<!italic>" + e+e+c+e+e),
                        mm.deserialize("<!italic>" + e+e+u2+e+e)
                )
                .build();

        inventory.setItemStack(4,  up2);
        inventory.setItemStack(13, up1);
        inventory.setItemStack(23, right1);
        inventory.setItemStack(24, right2);
        inventory.setItemStack(31, down1);
        inventory.setItemStack(40, down2);
        inventory.setItemStack(20, left2);
        inventory.setItemStack(21, left1);
        inventory.setItemStack(22, center);

        ItemStack treeMap = ItemStack.builder(Material.FILLED_MAP)
                .customName(mm.deserialize("<!italic><medium_green><bold>Singularity Tree"))
                .lore(
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+e+e+u15+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+u11+e+c+u14+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+c+e+c+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+u10+e+c+u13+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+c+e+e+c+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+u9+e+u12+c+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+c+e+c+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+u8+c+e+c+u7+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+c+u6+c+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+e+c+e+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+u44+c+u43+e+c+c+u39+e+e+u4+e+e+e+u17+c+u18+c+u19+c+u20+c+u21),
                        mm.deserialize("<!italic>"+u47+c+c+c+e+c+e+u40+e+c+e+e+c+e+e+e+c+e+e+e+e+e+e+e+c),
                        mm.deserialize("<!italic>"+e+c+e+u45+e+c+e+c+e+c+u3+c+u1+c+u5+c+u16+c+u24+c+u25+c+u48+e+u22),
                        mm.deserialize("<!italic>"+e+u46+e+e+e+u42+e+c+e+e+e+e+c+e+e+e+c+e+e+e+c+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+c+c+u41+e+e+e+e+u2+e+e+e+u23+e+e+e+u26+c+u27+c+u28),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+e+c+e+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+u30+c+u29+e+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+c+e+e+e+u35+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+u31+e+e+e+c+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+c+c+u33+c+u34+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+u32+e+c+e+c+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+e+e+c+e+u36+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+c+c+c+e+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+c+e+c+e+e+e+e+e+e+e+e+e+e+e+e),
                        mm.deserialize("<!italic>"+e+e+e+e+e+e+e+e+e+e+u38+e+u37+e+e+e+e+e+e+e+e+e+e+e+e)
                )
                .build();

        inventory.setItemStack(49, treeMap);

        ItemStack buyMax = null;
        if (!permanence) {
            buyMax = ItemStack.builder(Material.EMERALD_BLOCK)
                    .customName(mm.deserialize("<!italic><full_green><bold>Buy Max"))
                    .lore(
                            mm.deserialize("<!italic><gray>Buy every Singularity upgrade you can"),
                            mm.deserialize("<!italic><gray>afford and unlock, all at once!")
                    )
                    .build();
            inventory.setItemStack(53, buyMax);
        }
        final ItemStack buyMaxItem = buyMax;

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            ItemStack clicked = event.getClickedItem();
            if (buyMaxItem != null && clicked.equals(buyMaxItem)) {
                if (UpgradeHelper.buyMaxSingularityTree(player) > 0) {
                    InventoryGUIHandler.openGUI(player, new MainTree(permanence));
                }
            } else if (clicked.equals(center)) {
                InventoryGUIHandler.openGUI(player, new Center(permanence));
            } else if (clicked.equals(up1)) {
                InventoryGUIHandler.openGUI(player, new UpOne(permanence));
            } else if (clicked.equals(up2)) {
                InventoryGUIHandler.openGUI(player, new UpTwo(permanence));
            } else if (clicked.equals(down1)) {
                InventoryGUIHandler.openGUI(player, new DownOne(permanence));
            } else if (clicked.equals(down2)) {
                InventoryGUIHandler.openGUI(player, new DownTwo(permanence));
            } else if (clicked.equals(left1)) {
                InventoryGUIHandler.openGUI(player, new LeftOne(permanence));
            } else if (clicked.equals(left2)) {
                InventoryGUIHandler.openGUI(player, new LeftTwo(permanence));
            } else if (clicked.equals(right1)) {
                InventoryGUIHandler.openGUI(player, new RightOne(permanence));
            } else if (clicked.equals(right2)) {
                InventoryGUIHandler.openGUI(player, new RightTwo(permanence));
            }
        });

        return inventory;
    }
}
