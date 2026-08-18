package net.minecrement.ui.custom;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.challenges.ChallengeHandler;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Opens the Singularity Challenges menu for activating challenges and tracking SC1-5 progress and rewards.
 */
public class ChallengeGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private record Challenge(int id, String name, Material material, String modifier, String reward) {}

    private static final Challenge[] CHALLENGES = {
            new Challenge(1, "No Abilities", Material.IRON_PICKAXE,
                    "<gray>Abilities <red>cannot be used<gray>.",
                    "<gray>All ability cooldowns <medium_green>-10%<gray> (<medium_green>-15%<gray> after SC5)."),
            new Challenge(2, "No Talismans", Material.YELLOW_DYE,
                    "<gray>Talismans give <red>no stats<gray>.",
                    "<gray>Talismans are <medium_green>1.1x<gray> stronger (<medium_green>1.1125x<gray> after SC5)."),
            new Challenge(3, "Tier 1 Only", Material.WOODEN_PICKAXE,
                    "<gray>Gear is stuck at <white>Tier 1<gray>; breaking power is not required.",
                    "<gray>Gear is <medium_green>+1%<gray> stronger per Tier, compounding (<medium_green>1.1x<gray>/Tier after SC5)."),
            new Challenge(4, "Weaker Fortune", Material.LIME_DYE,
                    "<gray>Your <fortune> <gray>is raised to <red>^0.5<gray>.",
                    "<gray>Gain <medium_green>^1.01<gray> more <fortune> <gray>(<medium_green>^1.015<gray> after SC5)."),
            new Challenge(5, "Difficult Much?", Material.NETHER_STAR,
                    "<gray>SC1-4's modifiers are <red>all active at once<gray>.",
                    "<gray>Upgrades the rewards of SC1-4 to their stronger values."),
    };

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Singularity Challenges");

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            inventory.setItemStack(i, ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                    .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, Set.of()))
                    .customName(Component.empty())
                    .build());
        }

        List<Integer> completions = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.CHALLENGE_COMPLETIONS));
        List<Integer> activeChallenges = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.ACTIVE_CHALLENGES));

        ItemStack cancel = ItemStack.builder(Material.BARRIER)
                .customName(miniMessage.deserialize("<!italic><medium_red>Cancel Current Challenge"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><gray>Your current challenge: <medium_green>" + (activeChallenges.isEmpty() ? "None!" : "SC" + activeChallenges.getFirst())),
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to cancel!")
                )
                .build();
        inventory.setItemStack(8, cancel);

        int[] slots = {10, 11, 12, 13, 14};
        for (int i = 0; i < CHALLENGES.length; i++) {
            inventory.setItemStack(slots[i], buildChallengeItem(player, CHALLENGES[i], completions, activeChallenges));
        }

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            Player eventPlayer = event.getPlayer();
            ItemStack clicked = event.getClickedItem();

            if (clicked.equals(cancel)) {
                if (activeChallenges.isEmpty()) {
                    eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You do not have a challenge active!"));
                    eventPlayer.playSound(StaticSounds.ERROR.getSound());
                    return;
                }
                activeChallenges.clear();
                PlayerData.setData(eventPlayer, PlayerDataKey.ACTIVE_CHALLENGES, activeChallenges);
                PlayerData.updateTemporaryData(eventPlayer);
                eventPlayer.sendMessage(miniMessage.deserialize("<check> <green>You have cancelled your current challenge!"));
                eventPlayer.playSound(StaticSounds.SUCCESS.getSound());
                eventPlayer.closeInventory();
                return;
            }

            Integer challenge = clicked.getTag(Tag.Integer("challenge"));
            if (challenge == null) return;

            if (!activeChallenges.isEmpty()) {
                eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You already have a challenge active!"));
                eventPlayer.playSound(StaticSounds.ERROR.getSound());
                return;
            }
            BigDouble slSingularity = PlayerData.getData(eventPlayer, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY);
            if (slSingularity.lt(1)) {
                eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You must reach <singularity> <red>at least once this season before attempting Singularity Challenges!"));
                eventPlayer.playSound(StaticSounds.ERROR.getSound());
                return;
            }
            if (completions.contains(challenge)) {
                eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You have already completed this challenge!"));
                eventPlayer.playSound(StaticSounds.ERROR.getSound());
                return;
            }
            if (challenge == 5 && !(completions.contains(1) && completions.contains(2) && completions.contains(3) && completions.contains(4))) {
                eventPlayer.sendMessage(miniMessage.deserialize("<x> <red>You must complete SC1-SC4 before attempting SC5!"));
                eventPlayer.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            startChallenge(eventPlayer, challenge);
            eventPlayer.sendMessage(miniMessage.deserialize("<check> <green>You have started <medium_green>Singularity Challenge " + challenge + "<green>! Reach <singularity> <green>to complete it."));
            eventPlayer.playSound(StaticSounds.SUCCESS.getSound());
            eventPlayer.closeInventory();
        });

        return inventory;
    }

    /** Resets the player for a clean challenge climb: wipes coins and all four reset layers, and resets gear. */
    private void startChallenge(Player player, int challenge) {
        List<Integer> active = new ArrayList<>();
        active.add(challenge);
        PlayerData.setData(player, PlayerDataKey.ACTIVE_CHALLENGES, active);

        PlayerData.setData(player, PlayerDataKey.COINS, BigDouble.ZERO);
        PlayerData.setData(player, PlayerDataKey.REBIRTH, BigDouble.ZERO);
        PlayerData.setData(player, PlayerDataKey.PRESTIGE, BigDouble.ZERO);
        PlayerData.setData(player, PlayerDataKey.ASCENSION, BigDouble.ZERO);
        PlayerData.setData(player, PlayerDataKey.TRANSCENSION, BigDouble.ZERO);

        PlayerData.resetGear(player);
        if (challenge == 3 || challenge == 5) {
            PlayerData.setData(player, PlayerDataKey.PICKAXE_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.HELMET_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.CHESTPLATE_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.LEGGINGS_TIER, 1L);
            PlayerData.setData(player, PlayerDataKey.BOOTS_TIER, 1L);
        }

        ItemHandler.updateInventoryItems(player);
        PlayerData.updateTemporaryData(player);
    }

    /**
     * Builds the display item for one Singularity Challenge: its modifier, reward and active/completed state.
     * @param player the viewing player
     * @param challenge the challenge
     * @param completions the player's completed challenge numbers
     * @param activeChallenges the player's active challenge numbers
     * @return the challenge item
     */
    private ItemStack buildChallengeItem(Player player, Challenge challenge, List<Integer> completions, List<Integer> activeChallenges) {
        boolean completed = completions.contains(challenge.id());
        boolean active = activeChallenges.contains(challenge.id());
        boolean locked = challenge.id() == 5 && !(completions.contains(1) && completions.contains(2) && completions.contains(3) && completions.contains(4));
        boolean noSingularity = PlayerData.getData(player, PlayerDataKey.SEASONAL_LIFETIME_SINGULARITY).lt(1);

        Material material;
        String status;
        if (completed) {
            material = Material.LIME_STAINED_GLASS_PANE;
            status = "<medium_green>COMPLETED";
        } else if (active) {
            material = Material.YELLOW_STAINED_GLASS_PANE;
            status = "<medium_yellow>IN PROGRESS — reach Singularity to complete!";
        } else if (noSingularity) {
            material = Material.RED_STAINED_GLASS_PANE;
            status = "<red>Locked — reach Singularity once this season first.";
        } else if (locked) {
            material = Material.RED_STAINED_GLASS_PANE;
            status = "<red>Locked — complete SC1-SC4 first.";
        } else {
            material = challenge.material();
            status = "<medium_yellow>Click to start!";
        }

        List<Component> lore = new ArrayList<>();
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><medium_red><bold>MODIFIER"));
        lore.add(miniMessage.deserialize("<!italic>" + challenge.modifier()));
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic><medium_gold><bold>REWARD"));
        lore.add(miniMessage.deserialize("<!italic>" + challenge.reward()));
        lore.add(miniMessage.deserialize(""));
        lore.add(miniMessage.deserialize("<!italic>" + status));

        ItemStack item = ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><medium_purple><bold>SC" + challenge.id() + ": <reset><!italic><medium_purple>" + challenge.name()))
                .lore(lore)
                .build();
        return item.withTag(Tag.Integer("challenge"), challenge.id());
    }
}
