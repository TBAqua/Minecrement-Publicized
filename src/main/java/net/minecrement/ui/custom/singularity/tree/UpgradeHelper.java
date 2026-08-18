package net.minecrement.ui.custom.singularity.tree;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.StatModifier;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.playerdata.Rank;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.SingularityResetHelper;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Helpers shared by the Singularity-tree and Permanence-tree menus: building each node's display item
 * (buy view and permanence view), resolving its map-marker tag, and the purchase/permanence
 * transactions. It distinguishes purchased nodes from permanence-granted ones — granted nodes give
 * their effect but count as level 0 so the player cannot bridge off them — and fires the one-time
 * "Singularity broken" / "Permanence complete" broadcasts. Also provides the small layout utilities
 * for the 5-row sub-tree inventories.
 */
public class UpgradeHelper {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /** Singularity upgrades the player only has through permanence (effects apply, but they can't be bridged off of). */
    private static Set<String> grantedUpgrades(Player player) {
        return new HashSet<>(PlayerData.getData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES));
    }

    /**
     * Level of an upgrade counting only PURCHASED copies. Permanence-granted upgrades count as 0 here, so they
     * grant their effect (via TREE_UPGRADES) without letting the player bridge off them to buy downstream nodes.
     */
    private static int purchasedLevel(Map<String, Integer> treeUpgrades, Set<String> granted, TreeUpgrade upgrade) {
        return granted.contains(upgrade.name()) ? 0 : treeUpgrades.getOrDefault(upgrade.name(), 0);
    }

    /**
     * Builds the buy-view item for a Singularity-tree node: a coloured pane (green maxed, yellow
     * buyable, red locked) with the bonus and cost lines, noting when the effect is only active via
     * permanence and must be bought to bridge.
     *
     * @param player  the viewing player
     * @param upgrade the node to render
     * @return the node's item, tagged with its name
     */
    public static ItemStack createUpgradeItem(Player player, TreeUpgrade upgrade) {
        Map<String, Integer> owned = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        Set<String> granted = grantedUpgrades(player);
        boolean isGranted = granted.contains(upgrade.name());

        boolean isMaxed = purchasedLevel(owned, granted, upgrade) >= upgrade.getMaxLevel();
        boolean prereqMet = upgrade.arePrerequisitesMet(u -> purchasedLevel(owned, granted, u));

        Material material;
        if (isMaxed) material = Material.LIME_STAINED_GLASS_PANE;
        else if (prereqMet) material = Material.YELLOW_STAINED_GLASS_PANE;
        else material = Material.RED_STAINED_GLASS_PANE;

        PlayerDataKey<?> bonusStat = upgrade.getStatKey();
        double bonus = upgrade.getStatUpgradeValue();
        StatModifier statModifier = upgrade.getStatModifier();
        BigDouble cost = new BigDouble(upgrade.getCost());
        PlayerDataKey<?> costCurrency = upgrade.getCostCurrency();

        String bonusTag = "<" + bonusStat.name().toLowerCase() + ":" + bonus + ":" + statModifier.name().toLowerCase() + ":false:true>";
        String costTag = "<" + costCurrency.name().toLowerCase() + ":" + cost + ":none:false:true>";

        String bonusLine = upgrade.getDescription() != null ? upgrade.getDescription() : bonusTag;

        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><medium_gold><bold>BONUS"));
        lore.add(miniMessage.deserialize("<!italic>" + bonusLine));
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><medium_red><bold>COST"));
        lore.add(miniMessage.deserialize("<!italic>" + costTag));
        if (isGranted) {
            lore.add(miniMessage.deserialize(""));
            lore.add(miniMessage.deserialize("<!italic><dark_gray>Effect active via <permanence><dark_gray> — buy it to bridge."));
        }

        ItemStack item = ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_green>" + formatEnum(upgrade.name())))
                .lore(lore)
                .build();

        return item.withTag(Tag.String("name"), upgrade.name());
    }

    /** Returns <o>, <a>, or <l> tag based on the player's ownership status of the upgrade. */
    public static String upgradeTag(Player player, TreeUpgrade upgrade) {
        Map<String, Integer> owned = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        Set<String> granted = grantedUpgrades(player);
        if (PlayerData.getData(player, PlayerDataKey.PERMANENTED_UPGRADES).contains(upgrade.name())) return "<medium_purple>⬛";
        boolean isMaxed = purchasedLevel(owned, granted, upgrade) >= upgrade.getMaxLevel();
        boolean prereqMet = upgrade.arePrerequisitesMet(u -> purchasedLevel(owned, granted, u));
        if (isMaxed) return "<o>";
        if (prereqMet) return "<a>";
        return "<l>";
    }

    /**
     * Attempts to buy a singularity tree upgrade. Sends appropriate messages and sounds.
     * Returns true if the purchase succeeded.
     */
    @SuppressWarnings("unchecked")
    public static boolean tryBuyUpgrade(Player player, TreeUpgrade upgrade) {
        Map<String, Integer> treeUpgrades = new HashMap<>(PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES));
        Set<String> granted = grantedUpgrades(player);

        if (!upgrade.arePrerequisitesMet(u -> purchasedLevel(treeUpgrades, granted, u))) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You must purchase the previous upgrade first!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return false;
        }

        if (purchasedLevel(treeUpgrades, granted, upgrade) >= upgrade.getMaxLevel()) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You already have this upgrade!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return false;
        }

        BigDouble balance = (BigDouble) PlayerData.getData(player, (PlayerDataKey<BigDouble>) upgrade.getCostCurrency());
        if (balance.lt(upgrade.getCost())) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You cannot afford this upgrade."));
            player.playSound(StaticSounds.ERROR.getSound());
            return false;
        }

        PlayerData.setData(player, (PlayerDataKey<BigDouble>) upgrade.getCostCurrency(), balance.sub(upgrade.getCost()));
        if (granted.remove(upgrade.name())) {
            PlayerData.setData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES, new ArrayList<>(granted));
        } else {
            treeUpgrades.merge(upgrade.name(), 1, Integer::sum);
            PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, treeUpgrades);
        }
        player.sendMessage(miniMessage.deserialize("<check> <green>You have purchased <medium_green>" + formatEnum(upgrade.name()) + "<green>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());
        PlayerData.updateTemporaryData(player);

        if (SingularityResetHelper.hasFullSingularityTree(player)) {
            announceSingularityBroken(player);
        }

        return true;
    }

    /**
     * Buys every Singularity tree node the player can currently reach and afford, looping until no further
     * purchase is possible (so buying a prerequisite this pass unlocks its children for the next pass).
     * Operates only on the Singularity tree (SINGULARITY currency, single-level nodes) — never the
     * Break-Singularity multi-level nodes or the reset-layer/team trees. Returns the number of nodes bought.
     */
    @SuppressWarnings("unchecked")
    public static int buyMaxSingularityTree(Player player) {
        Map<String, Integer> treeUpgrades = new HashMap<>(PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES));
        Set<String> granted = grantedUpgrades(player);

        int bought = 0;
        boolean progress = true;
        while (progress) {
            progress = false;
            for (TreeUpgrade upgrade : TreeUpgrade.values()) {
                if (upgrade.getCostCurrency() != PlayerDataKey.SINGULARITY || upgrade.getMaxLevel() != 1) continue;
                if (purchasedLevel(treeUpgrades, granted, upgrade) >= upgrade.getMaxLevel()) continue;
                if (!upgrade.arePrerequisitesMet(u -> purchasedLevel(treeUpgrades, granted, u))) continue;

                BigDouble balance = (BigDouble) PlayerData.getData(player, (PlayerDataKey<BigDouble>) upgrade.getCostCurrency());
                if (balance.lt(upgrade.getCost())) continue;

                PlayerData.setData(player, (PlayerDataKey<BigDouble>) upgrade.getCostCurrency(), balance.sub(upgrade.getCost()));
                if (granted.remove(upgrade.name())) {
                    PlayerData.setData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES, new ArrayList<>(granted));
                } else {
                    treeUpgrades.merge(upgrade.name(), 1, Integer::sum);
                }
                bought++;
                progress = true;
            }
        }

        if (bought == 0) {
            player.sendMessage(miniMessage.deserialize("<x> <red>There are no upgrades you can afford and unlock right now!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return 0;
        }

        PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, treeUpgrades);
        PlayerData.updateTemporaryData(player);
        player.sendMessage(miniMessage.deserialize("<check> <green>You have purchased <white>" + bought
                + " <green>Singularity upgrade" + (bought == 1 ? "" : "s") + "!"));
        player.playSound(StaticSounds.SUCCESS.getSound());

        if (SingularityResetHelper.hasFullSingularityTree(player)) {
            announceSingularityBroken(player);
        }

        return bought;
    }

    /** Global broadcast for breaking the Singularity — fires only the first time ever for a player. */
    private static void announceSingularityBroken(Player player) {
        if (PlayerData.getData(player, PlayerDataKey.HAS_BROKEN_SINGULARITY)) return;
        PlayerData.setData(player, PlayerDataKey.HAS_BROKEN_SINGULARITY, true);
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(p -> {
            p.sendMessage(miniMessage.deserialize(
                    "<full_green><bold>SINGULARITY BROKEN! </bold>" + rank.getDisplayName() + " " + player.getUsername()
                    + " <gray>has completed the entire <singularity> <full_green>Tree <gray>and <medium_red><bold>BROKE </bold><singularity><gray>!"
            ));
            p.playSound(StaticSounds.SUCCESS.getSound());
        });
    }

    /** Global broadcast for completing the Permanence tree — fires only the first time ever for a player. */
    private static void announcePermanenceTreeCompleted(Player player) {
        if (PlayerData.getData(player, PlayerDataKey.HAS_COMPLETED_PERMANENCE_TREE)) return;
        PlayerData.setData(player, PlayerDataKey.HAS_COMPLETED_PERMANENCE_TREE, true);
        Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
        MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(p -> {
            p.sendMessage(miniMessage.deserialize(
                    "<medium_purple><bold>PERMANENCE COMPLETE! </bold>" + rank.getDisplayName() + " " + player.getUsername()
                    + " <gray>has permanented the entire <permanence> <medium_purple>Tree<gray>!"
            ));
            p.playSound(StaticSounds.SUCCESS.getSound());
        });
    }

    /** Builds the permanence-mode version of an upgrade item (shows permanence status instead of buy info). */
    public static ItemStack createPermanenceItem(Player player, TreeUpgrade upgrade) {
        Map<String, Integer> owned = PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES);
        List<String> permanented = PlayerData.getData(player, PlayerDataKey.PERMANENTED_UPGRADES);
        Set<String> granted = grantedUpgrades(player);
        boolean isPermanented = permanented.contains(upgrade.name());
        boolean isPurchased = owned.containsKey(upgrade.name()) && !granted.contains(upgrade.name());

        Material material = isPermanented ? Material.PURPLE_STAINED_GLASS_PANE : Material.YELLOW_STAINED_GLASS_PANE;

        PlayerDataKey<?> bonusStat = upgrade.getStatKey();
        String bonusTag = "<" + bonusStat.name().toLowerCase() + ":" + upgrade.getStatUpgradeValue() + ":" + upgrade.getStatModifier().name().toLowerCase() + ":false:true>";
        String bonusLine = upgrade.getDescription() != null ? upgrade.getDescription() : bonusTag;

        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><medium_gold><bold>BONUS"));
        lore.add(miniMessage.deserialize("<!italic>" + bonusLine));
        lore.add(miniMessage.deserialize(""));
        if (isPermanented) {
            lore.add(miniMessage.deserialize("<!italic><medium_purple><bold>PERMANENTED"));
            lore.add(miniMessage.deserialize("<!italic><dark_gray>Survives <purification><dark_gray>."));
            if (!isPurchased) {
                lore.add(miniMessage.deserialize("<!italic><dark_gray>Effect only — buy it in the tree to bridge."));
            }
        } else {
            lore.add(miniMessage.deserialize("<!italic><medium_yellow>Click to permanence <gray>(1 <permanence> <gray>Point)"));
            if (!isPurchased) {
                lore.add(miniMessage.deserialize("<!italic><dark_gray>You don't own this — permanencing grants its effect only."));
            }
        }

        ItemStack item = ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic>" + (isPermanented ? "<medium_purple>" : "<medium_green>") + formatEnum(upgrade.name())))
                .lore(lore)
                .build();
        return item.withTag(Tag.String("name"), upgrade.name());
    }

    /** Replaces every upgrade item already placed in the inventory with its permanence-mode counterpart. */
    public static void applyPermanenceView(Inventory inventory, Player player) {
        for (int i = 0; i < inventory.getInnerSize(); i++) {
            String name = inventory.getItemStack(i).getTag(Tag.String("name"));
            if (name == null) continue;
            try {
                inventory.setItemStack(i, createPermanenceItem(player, TreeUpgrade.valueOf(name)));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    /**
     * Spends 1 Permanence Point to permanent a singularity upgrade. The upgrade does NOT need to be owned: if it
     * isn't, permanencing grants its effect (adds it to TREE_UPGRADES) and marks it permanence-granted, so it gives
     * its effect and survives Purification but can't be bridged off of until actually purchased. Returns true on success.
     */
    public static boolean tryPermanenceUpgrade(Player player, TreeUpgrade upgrade) {
        if (upgrade.getCostCurrency() != PlayerDataKey.SINGULARITY) {
            player.sendMessage(miniMessage.deserialize("<x> <red>Only Singularity upgrades can be permanenced!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return false;
        }
        List<String> permanented = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.PERMANENTED_UPGRADES));
        if (permanented.contains(upgrade.name())) {
            player.sendMessage(miniMessage.deserialize("<x> <red>This upgrade is already permanented!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return false;
        }
        long points = PlayerData.getData(player, PlayerDataKey.PERMANENCE_POINTS);
        if (points < 1) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You don't have any <permanence> <red>Points!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return false;
        }
        PlayerData.setData(player, PlayerDataKey.PERMANENCE_POINTS, points - 1);
        permanented.add(upgrade.name());
        PlayerData.setData(player, PlayerDataKey.PERMANENTED_UPGRADES, permanented);

        Map<String, Integer> treeUpgrades = new HashMap<>(PlayerData.getData(player, PlayerDataKey.TREE_UPGRADES));
        Set<String> granted = grantedUpgrades(player);
        boolean isPurchased = treeUpgrades.containsKey(upgrade.name()) && !granted.contains(upgrade.name());
        if (!isPurchased) {
            treeUpgrades.put(upgrade.name(), 1);
            PlayerData.setData(player, PlayerDataKey.TREE_UPGRADES, treeUpgrades);
            granted.add(upgrade.name());
            PlayerData.setData(player, PlayerDataKey.PERMANENCE_GRANTED_UPGRADES, new ArrayList<>(granted));
        }
        PlayerData.updateTemporaryData(player);

        player.sendMessage(miniMessage.deserialize("<check> <green>You have permanented <medium_green>" + formatEnum(upgrade.name()) + "<green>!"));
        player.playSound(StaticSounds.SUCCESS.getSound());

        if (SingularityResetHelper.hasFullPermanenceTree(player)) {
            announcePermanenceTreeCompleted(player);
            announceSingularityBroken(player);
        }

        return true;
    }

    /** Creates a background glass pane with no tooltip. */
    public static ItemStack pane(Material material) {
        return ItemStack.builder(material)
                .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                .customName(Component.empty())
                .build();
    }

    /**
     * Fills a 5-row (45-slot) inventory with the standard singularity sub-tree layout:
     * gray panes everywhere, then white panes at col 1 and col 7 (the 5×5 side borders).
     */
    public static void setupInventory(Inventory inventory) {
        ItemStack gray  = pane(Material.GRAY_STAINED_GLASS_PANE);
        ItemStack white = pane(Material.WHITE_STAINED_GLASS_PANE);
        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, gray);
        }
        for (int row = 0; row < 5; row++) {
            inventory.setItemStack(row * 9 + 1, white);
            inventory.setItemStack(row * 9 + 7, white);
        }
    }

    /**
     * Turns an UPPER_SNAKE_CASE enum name into a "Title Case" display string.
     *
     * @param name the enum constant name
     * @return the human-readable label
     */
    public static String formatEnum(String name) {
        String[] parts = name.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
        return sb.toString().trim();
    }
}
