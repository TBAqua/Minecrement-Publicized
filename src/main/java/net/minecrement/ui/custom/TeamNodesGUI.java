package net.minecrement.ui.custom;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.RequirementOperation;
import net.minecrement.playerdata.TreeUpgrade;
import net.minecrement.statics.StaticSounds;
import net.minecrement.teams.Team;
import net.minecrement.teams.TeamHandler;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Opens the team upgrade-node tree, where teams spend trophies on shared upgrades.
 */
public class TeamNodesGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Logger log = LoggerFactory.getLogger(TeamNodesGUI.class);
    private static final String GUI_TITLE = "Team Upgrade Tree";

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, GUI_TITLE);

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()))
                    .customName(Component.empty())
                    .build());
        }

        inventory.setItemStack(1, createUpgradeItem(player, TreeUpgrade.TROPHY_MULTIPLIER));
        inventory.setItemStack(2, createUpgradeItem(player, TreeUpgrade.BONUS_TEAM_MEMBER));
        inventory.setItemStack(3, createUpgradeItem(player, TreeUpgrade.FORTUNE_1));
        inventory.setItemStack(11, createUpgradeItem(player, TreeUpgrade.TEAM_MINING_SPEED_1));
        inventory.setItemStack(20, createUpgradeItem(player, TreeUpgrade.FORTUNE_2));
        inventory.setItemStack(29, createUpgradeItem(player, TreeUpgrade.FORTUNE_3));
        inventory.setItemStack(21, createUpgradeItem(player, TreeUpgrade.TALISMAN_LUCK));
        inventory.setItemStack(22, createUpgradeItem(player, TreeUpgrade.FORTUNE_4));
        inventory.setItemStack(23, createUpgradeItem(player, TreeUpgrade.FORTUNE_5));
        inventory.setItemStack(31, createUpgradeItem(player, TreeUpgrade.XP_YIELD));
        inventory.setItemStack(40, createUpgradeItem(player, TreeUpgrade.FORTUNE_6));
        inventory.setItemStack(49, createUpgradeItem(player, TreeUpgrade.FORTUNE_7));
        inventory.setItemStack(41, createUpgradeItem(player, TreeUpgrade.FORTUNE_8));
        inventory.setItemStack(42, createUpgradeItem(player, TreeUpgrade.FORTUNE_9));
        inventory.setItemStack(43, createUpgradeItem(player, TreeUpgrade.FORTUNE_10));

        String teamString = TeamHandler.getTeamByMember(player.getUuid());
        Team team = TeamHandler.getTeam(teamString);

        ItemStack trophyItem = ItemStack.builder(Material.BELL)
                .customName(miniMessage.deserialize("<!italic><medium_green>Team Trophies"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>You have <trophies:" + team.trophies() + ":none:false:true><gray>!")
                )
                .build();

        inventory.setItemStack(8, trophyItem);

        ItemStack xpItem = ItemStack.builder(Material.EXPERIENCE_BOTTLE)
                .customName(miniMessage.deserialize("<!italic><medium_green>Team Levels"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Your team is <team_level_" + team.level() + "> <gray>with <light_gray>" + team.xp() + "<dark_gray>/<light_gray>" + TeamHandler.getXPRequired(teamString) + " <gray>XP!")
                )
                .build();

        inventory.setItemStack(45, xpItem);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);

            ItemStack clicked = event.getClickedItem();
            if (clicked.isAir()) return;

            String upgradeName = clicked.getTag(Tag.String("upgrade_name"));
            if (upgradeName == null) return;

            TreeUpgrade upgrade = TreeUpgrade.valueOf(upgradeName);
            String teamName = TeamHandler.getTeamByMember(player.getUuid());

            if (teamName == null) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You are not in a team!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            int currentLevel = team.upgrades().getOrDefault(upgrade, 0);
            double trophies = team.trophies();

            if (currentLevel >= upgrade.getMaxUpgradeLevel()) {
                player.sendMessage(miniMessage.deserialize("<x> <red>This upgrade is already maxed!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            if (team.level() < upgrade.getRequiredTeamLevel()) {
                player.sendMessage(miniMessage.deserialize("<x> <red>Your team must be Level " + upgrade.getRequiredTeamLevel() + "!"));
                return;
            }

            if (!upgrade.arePrerequisitesMet(u -> team.upgrades().getOrDefault(u, 0))) {
                player.sendMessage(miniMessage.deserialize("<x> <red>Prerequisites not met!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            double cost = upgrade.getCostAtLevel(currentLevel).toDouble();
            if (trophies < cost) {
                player.sendMessage(miniMessage.deserialize("<x> <red>Your team needs <trophies:" + cost + "><red>!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            Map<TreeUpgrade, Integer> updatedUpgrades = new HashMap<>(team.upgrades());
            updatedUpgrades.merge(upgrade, 1, Integer::sum);

            Team updatedTeam = new Team(
                    trophies - cost,
                    team.level(),
                    team.xp(),
                    team.owner(),
                    team.members(),
                    team.invited(),
                    team.maxMembers(),
                    team.tag(),
                    updatedUpgrades
            );

            TeamHandler.modifyTeam(teamName, updatedTeam);

            player.playSound(StaticSounds.SUCCESS.getSound());

            updateForTeam(updatedTeam);
        });

        return inventory;
    }

    /**
     * Re-renders the menu for the given team's current upgrade levels and trophy balance.
     * @param team the team to render
     */
    private void updateForTeam(Team team) {
        for (java.util.UUID memberUuid : team.members()) {
            Player member = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(memberUuid);

            if (member != null) {
                member.playSound(StaticSounds.SUCCESS.getSound());

                AbstractInventory openInventory = member.getOpenInventory();
                if (openInventory instanceof Inventory inventory) {
                    if (inventory.getTitle().equals(Component.text(GUI_TITLE))) {
                        InventoryGUIHandler.openGUI(member, new TeamNodesGUI());
                    }
                }
            }
        }
    }

    /**
     * Builds the display item for a team-upgrade node: its level, effect and trophy cost.
     * @param player the viewing player
     * @param upgrade the team upgrade
     * @return the node item
     */
    private ItemStack createUpgradeItem(Player player, TreeUpgrade upgrade) {
        String teamName = TeamHandler.getTeamByMember(player.getUuid());
        if (teamName == null) return ItemStack.of(Material.BARRIER);

        Team team = TeamHandler.getTeam(teamName);
        int currentLevel = team.upgrades().getOrDefault(upgrade, 0);

        boolean isMaxed = currentLevel >= upgrade.getMaxUpgradeLevel();
        boolean meetsTeamLevel = team.level() >= upgrade.getRequiredTeamLevel();

        boolean meetsPrereq = upgrade.arePrerequisitesMet(u -> team.upgrades().getOrDefault(u, 0));

        Material material;
        if (isMaxed) material = Material.LIME_STAINED_GLASS_PANE;
        else if (meetsTeamLevel && meetsPrereq) material = Material.YELLOW_STAINED_GLASS_PANE;
        else material = Material.RED_STAINED_GLASS_PANE;

        double nextValue = upgrade.getValueAtLevel(currentLevel + 1);
        double currentCost = upgrade.getCostAtLevel(currentLevel).toDouble();

        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize("<!italic><gray>Level: <white>" + currentLevel + " / " + upgrade.getMaxUpgradeLevel()));
        lore.add(Component.empty());
        lore.add(miniMessage.deserialize("<!italic><medium_gold><bold>NEXT LEVEL BONUS"));

        if (upgrade.equals(TreeUpgrade.BONUS_TEAM_MEMBER)) {
            lore.add(miniMessage.deserialize("<!italic><team_members:1:add:false:true>"));
        } else if (upgrade.name().contains("AUTO_GAIN")) {
            String type = upgrade.name().split("_")[0].toLowerCase();
            lore.add(miniMessage.deserialize("<!italic><light_gray>Automatically gain <medium_gold>1% <" + type + "> <light_gray>per second!"));
        } else if (upgrade.equals(TreeUpgrade.TROPHY_MULTIPLIER)) {
            lore.add(miniMessage.deserialize("<!italic><trophies:" + nextValue + ":multiply:false:true>"));
        } else {
            String statKey = upgrade.getTeamStatKey().toLowerCase();
            String modifierType = upgrade.getStatModifier().name().toLowerCase();

            lore.add(miniMessage.deserialize("<!italic><" + statKey + ":" + nextValue + ":" + modifierType + ":false:true>"));
        }

        lore.add(Component.empty());
        lore.add(miniMessage.deserialize("<!italic><medium_red><bold>UPGRADE COST"));
        lore.add(isMaxed ? miniMessage.deserialize("<!italic><medium_green>MAXED") : miniMessage.deserialize("<!italic><trophies:" + currentCost + ">"));

        if (!meetsTeamLevel || !meetsPrereq) {
            lore.add(Component.empty());
            if (!meetsTeamLevel) lore.add(miniMessage.deserialize("<!italic><red>Requires Team Level " + upgrade.getRequiredTeamLevel()));
            if (!meetsPrereq) {
                List<Map<TreeUpgrade, Integer>> prereqs = upgrade.getPrerequisites();
                String opLabel = upgrade.getRequirementOperation() == RequirementOperation.OR ? "<gray>OR " : "<gray>AND ";
                for (int i = 0; i < prereqs.size(); i++) {
                    for (Map.Entry<TreeUpgrade, Integer> e : prereqs.get(i).entrySet()) {
                        String prefix = i > 0 ? opLabel : "";
                        lore.add(miniMessage.deserialize("<!italic><red>" + prefix + "Requires " + formatEnum(e.getKey().name()) + " Lvl " + e.getValue()));
                    }
                }
            }
        }

        return ItemStack.builder(material)
                .customName(miniMessage.deserialize("<!italic><medium_green>" + formatEnum(upgrade.name())))
                .lore(lore)
                .build()
                .withTag(Tag.String("upgrade_name"), upgrade.name());
    }

    /**
     * Turns an UPPER_SNAKE_CASE enum name into a Title Case label.
     * @param name the enum constant name
     * @return the human-readable label
     */
    private static String formatEnum(String name) {
        String[] parts = name.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}