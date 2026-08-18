package net.minecrement.ui.custom;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.statics.StaticSymbols;
import net.minecrement.tokens.TokenHandler;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Token upgrade tree (/tokens). Layout (3 rows):
 *   ooooooooo
 *   otoxofomo
 *   ooooooooo
 */
public class TokenGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private static final Map<TokenHandler.Node, Integer> SLOTS = new HashMap<>();
    private static final Map<TokenHandler.Node, Material> MATERIALS = new HashMap<>();
    static {
        SLOTS.put(TokenHandler.Node.TOKEN_YIELD_MULT, 10);
        SLOTS.put(TokenHandler.Node.XP_YIELD_MULT, 12);
        SLOTS.put(TokenHandler.Node.FORTUNE_MULT, 14);
        SLOTS.put(TokenHandler.Node.MASTERY_YIELD_MULT, 16);
        MATERIALS.put(TokenHandler.Node.TOKEN_YIELD_MULT, Material.SUNFLOWER);
        MATERIALS.put(TokenHandler.Node.XP_YIELD_MULT, Material.EXPERIENCE_BOTTLE);
        MATERIALS.put(TokenHandler.Node.FORTUNE_MULT, Material.LIME_DYE);
        MATERIALS.put(TokenHandler.Node.MASTERY_YIELD_MULT, Material.GLISTERING_MELON_SLICE);
    }

    /**
     * Opens the Token upgrade menu, rendering it and wiring clicks so that clicking a node attempts to
     * buy the next level and re-renders.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Token Upgrades!");
        render(player, inventory);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            int slot = event.getSlot();
            TokenHandler.Node node = nodeAtSlot(slot);
            if (node == null) return;
            tryBuy(player, node);
            render(player, inventory);
        });

        return inventory;
    }

    /**
     * Fills the inventory with glass-pane filler and places each Token node's item in its slot.
     *
     * @param player    the viewing player
     * @param inventory the inventory to populate
     */
    private void render(Player player, Inventory inventory) {
        ItemStack filler = ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                .build();
        for (int i = 0; i < inventory.getInnerSize(); i++) inventory.setItemStack(i, filler);

        for (TokenHandler.Node node : TokenHandler.Node.values()) {
            inventory.setItemStack(SLOTS.get(node), buildNodeItem(player, node));
        }
    }

    /**
     * @param slot the clicked slot
     * @return the Token node placed at that slot, or {@code null} if none
     */
    private TokenHandler.Node nodeAtSlot(int slot) {
        for (Map.Entry<TokenHandler.Node, Integer> e : SLOTS.entrySet()) {
            if (e.getValue() == slot) return e.getKey();
        }
        return null;
    }

    /**
     * Builds the display item for a node: its name, effect lines, current level/cap and either a
     * "maxed out" line or the cost to buy the next level.
     *
     * @param player the viewing player
     * @param node   the node to render
     * @return the node's item
     */
    private ItemStack buildNodeItem(Player player, TokenHandler.Node node) {
        long level = node.level(player);
        boolean atCap = node.atCap(player);

        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        for (String line : effectLines(node, level)) {
            lore.add(miniMessage.deserialize("<!italic><dark_gray> " + StaticSymbols.DIAMOND.getSymbol() + " " + line));
        }
        lore.add(miniMessage.deserialize(""));
        String capStr = node.uncapped() ? "<medium_gray>(No Cap)" : "<medium_gray>(<light_gray>" + node.cap() + "<medium_gray> max)";
        lore.add(miniMessage.deserialize("<!italic><gray>Level: <medium_yellow>" + level + " " + capStr));

        if (atCap) {
            lore.add(miniMessage.deserialize("<!italic><medium_green>Maxed out!"));
        } else {
            BigDouble cost = node.cost(player);
            lore.add(miniMessage.deserialize("<!italic><medium_yellow>Click to buy for <token:" + cost + ":none:false:true><medium_yellow>!"));
        }

        return ItemStack.builder(MATERIALS.get(node))
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + nodeName(node)))
                .lore(lore)
                .build();
    }

    /**
     * @param node the node
     * @return the node's coloured display name
     */
    private String nodeName(TokenHandler.Node node) {
        return switch (node) {
            case TOKEN_YIELD_MULT -> "<medium_yellow><bold>Token Yield Multiplier";
            case XP_YIELD_MULT -> "<light_blue><bold>XP Yield Multiplier";
            case FORTUNE_MULT -> "<medium_green><bold>Fortune Multiplier";
            case MASTERY_YIELD_MULT -> "<medium_yellow><bold>Mastery XP Yield Multiplier";
        };
    }

    /**
     * @param node  the node
     * @param level the node's current level
     * @return the description and current-effect lines for the node's lore
     */
    private List<String> effectLines(TokenHandler.Node node, long level) {
        return switch (node) {
            case TOKEN_YIELD_MULT -> List.of(
                    "<gray>Multiplies <token_yield> <gray>by <white>2.125x <gray>per level.",
                    "<gray>Current: <white>" + formatPow2(level) + "x");
            case XP_YIELD_MULT -> List.of(
                    "<gray>Grants <white>+^0.01 <xp_yield> <gray>per level.",
                    "<gray>Current: <white>^" + fmt(1.0 + 0.01 * level));
            case FORTUNE_MULT -> List.of(
                    "<gray>Grants <white>+^0.01 <fortune> <gray>per level.",
                    "<gray>Current: <white>^" + fmt(1.0 + 0.01 * level));
            case MASTERY_YIELD_MULT -> List.of(
                    "<gray>Multiplies <mastery_xp_yield> <gray>by <white>1.1x <gray>per level.",
                    "<gray>Current: <white>" + NumberFormatUtil.format(new BigDouble(1.1).pow(level)) + "x");
        };
    }

    /**
     * @param level the node level
     * @return the formatted {@code 2.125^level} Token Yield multiplier
     */
    private String formatPow2(long level) {
        return NumberFormatUtil.format(new BigDouble(2.125).pow(level));
    }

    /**
     * @param d a value
     * @return the value formatted to two decimal places
     */
    private String fmt(double d) {
        return String.format("%.2f", d);
    }

    /**
     * Attempts to buy the next level of a node: rejects it (with feedback) if maxed or unaffordable,
     * otherwise spends the Tokens, raises the level, refreshes the player's stats and confirms.
     *
     * @param player the buying player
     * @param node   the node to upgrade
     */
    private void tryBuy(Player player, TokenHandler.Node node) {
        if (node.atCap(player)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>This upgrade is already maxed out!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }
        BigDouble cost = node.cost(player);
        BigDouble owned = PlayerData.getData(player, PlayerDataKey.TOKEN);
        if (owned.lt(cost)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You cannot afford this! <gray>(Cost: <token:" + cost + ":none:false:true><gray>)"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }
        PlayerData.setData(player, PlayerDataKey.TOKEN, owned.sub(cost));
        long newLevel = node.level(player) + 1;
        PlayerData.setData(player, node.levelKey(), newLevel);
        PlayerData.updateTemporaryData(player);
        player.playSound(StaticSounds.SUCCESS.getSound());
        player.sendMessage(miniMessage.deserialize("<check> <green>Upgraded " + nodeName(node) + " <green>to level <white>" + newLevel + "<green>!"));
    }
}
