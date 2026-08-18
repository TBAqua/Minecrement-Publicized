package net.minecrement.ui.custom;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.Pass;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.ui.InventoryGUIHandler;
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
import java.util.Set;

/**
 * Opens the {@code /abilities} menu for viewing, equipping and managing the player's pickaxe abilities.
 */
public class AbilityGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final int[] SLOT_MAP = {1, 2, 3, 5, 6, 7};

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, "Abilities");

        ItemStack filler = ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, Set.of()))
                .customName(Component.empty())
                .build();

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            int row = i / 9;
            int column = i % 9;

            if (row <= 1 || row == 5 || column == 0 || column == 8) {
                inventory.setItemStack(i, filler);
            }
        }

        List<String> equippedAbilities = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.EQUIPED_ABILITIES));
        List<String> ownedAbilities = new ArrayList<>(PlayerData.getData(player, PlayerDataKey.OWNED_ABILITIES));
        int abilitySlots = PlayerData.getData(player, PlayerDataKey.ABILITY_SLOTS);

        ItemStack emptySlot = ItemStack.builder(Material.BLACK_STAINED_GLASS_PANE)
                .customName(miniMessage.deserialize("<!italic><dark_gray>Empty Slot"))
                .build();

        for (String ownedAbility : ownedAbilities) {
            ItemStack icon = AbilityHandler.get(ownedAbility).getIcon();
            List<Component> currentLore = icon.get(DataComponents.LORE);
            if (currentLore == null) {
                currentLore = new ArrayList<>();
            }
            List<Component> defaultLore = new ArrayList<>(currentLore);
            defaultLore.add(Component.empty());
            defaultLore.add(miniMessage.deserialize("<!italic><medium_yellow>Click to equip!"));
            inventory.addItemStack(
                    icon.withLore(
                        defaultLore
                    ).withTag(Tag.String("ability"), ownedAbility)
            );
        }

        for (int i = 0; i < SLOT_MAP.length; i++) {
            int inventorySlot = SLOT_MAP[i];

            if (i < abilitySlots) {
                if (i < equippedAbilities.size()) {
                    String abilityId = equippedAbilities.get(i);
                    ItemStack equippedIcon = AbilityHandler.get(abilityId).getIcon();
                    List<Component> lore = new ArrayList<>(equippedIcon.get(DataComponents.LORE) != null ? equippedIcon.get(DataComponents.LORE) : List.of());
                    lore.add(Component.empty());
                    lore.add(miniMessage.deserialize("<!italic><medium_yellow>Click to unequip!"));

                    inventory.setItemStack(inventorySlot, equippedIcon.withTag(Tag.String("ability"), abilityId).withLore(lore));
                } else {
                    inventory.setItemStack(inventorySlot, emptySlot);
                }
            } else {
                inventory.setItemStack(inventorySlot, buildLockedSlot(i));
            }
        }

        ItemStack abilityIndex = ItemStack.builder(Material.BOOK)
                .customName(miniMessage.deserialize("<!italic><medium_green>Ability Index"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic><medium_yellow>Click to open!")
                )
                .build();

        inventory.setItemStack(53, abilityIndex);

        inventory.setItemStack(45, buildSlotRequirements(player, abilitySlots));

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            String abilityString = event.getClickedItem().getTag(Tag.String("ability"));

            if (event.getClickedItem().equals(abilityIndex)) {
                InventoryGUIHandler.openGUI(player, new AbilityIndexGUI());
                return;
            }

            if (!event.getClickedItem().hasTag(Tag.String("ability"))) return;

            HashMap<String, Long> activeAbilities = new HashMap<>(PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES));

            if (activeAbilities.containsKey(abilityString)) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You cannot change abilities while one is active!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            if (event.getSlot() > 0 && event.getSlot() < 8 && event.getSlot() != 4) {
                player.playSound(StaticSounds.UNEQUIP.getSound());
                equippedAbilities.remove(abilityString);
                PlayerData.setData(player, PlayerDataKey.EQUIPED_ABILITIES, equippedAbilities);
                ItemHandler.updateInventoryItems(player);
                InventoryGUIHandler.openGUI(player, this);
                return;
            }

            if (equippedAbilities.size() + 1 > abilitySlots) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You have reached the maximum amount of equipped abilities!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            if (equippedAbilities.contains(abilityString)) {
                player.sendMessage(miniMessage.deserialize("<x> <red>You have already equipped this ability!"));
                player.playSound(StaticSounds.ERROR.getSound());
                return;
            }

            equippedAbilities.add(abilityString);
            PlayerData.setData(player, PlayerDataKey.EQUIPED_ABILITIES, equippedAbilities);
            ItemHandler.updateInventoryItems(player);
            player.playSound(StaticSounds.EQUIP.getSound());
            InventoryGUIHandler.openGUI(player, this);
        });

        return inventory;
    }

    /** The unlock requirement text for the ability slot at the given index (level milestones, then the pass). */
    private static String requirementFor(int slotIndex) {
        double[] thresholds = PlayerData.ABILITY_SLOT_LEVEL_THRESHOLDS;
        if (slotIndex < thresholds.length) {
            return "<gray>Reach <level><gray> <white>" + NumberFormatUtil.format(thresholds[slotIndex]);
        }
        return "<gray>Own the " + Pass.ABILITY_SLOT_PASS.getDisplayName();
    }

    /**
     * Builds the locked-slot item shown for an ability slot the player hasn't unlocked yet.
     * @param slotIndex the 1-based slot index
     * @return the locked-slot item
     */
    private ItemStack buildLockedSlot(int slotIndex) {
        return ItemStack.builder(Material.RED_STAINED_GLASS_PANE)
                .customName(miniMessage.deserialize("<!italic><red>Locked Slot"))
                .lore(
                        miniMessage.deserialize(""),
                        miniMessage.deserialize("<!italic>" + requirementFor(slotIndex) + " <gray>to unlock!")
                )
                .build();
    }

    /**
     * Builds the info item describing how many ability slots are unlocked and what unlocks the next.
     * @param player the viewing player
     * @param unlockedSlots the player's current slot count
     * @return the requirements info item
     */
    private ItemStack buildSlotRequirements(Player player, int unlockedSlots) {
        double level = PlayerData.getData(player, PlayerDataKey.LEVEL);
        boolean hasPass = PlayerData.getData(player, PlayerDataKey.PASSES).contains(Pass.ABILITY_SLOT_PASS.name());
        double[] thresholds = PlayerData.ABILITY_SLOT_LEVEL_THRESHOLDS;
        int totalSlots = thresholds.length + 1;

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(miniMessage.deserialize("<!italic><gray>Unlocked: <medium_green>" + unlockedSlots + "<gray>/<medium_green>" + totalSlots));
        lore.add(Component.empty());
        for (int i = 0; i < thresholds.length; i++) {
            boolean met = level >= thresholds[i];
            lore.add(miniMessage.deserialize("<!italic>" + (met ? "<check>" : "<x>") + " <gray>Slot " + (i + 1) + ": <white>Level " + NumberFormatUtil.format(thresholds[i])));
        }
        lore.add(miniMessage.deserialize("<!italic>" + (hasPass ? "<check>" : "<x>") + " <gray>Slot " + totalSlots + ": " + Pass.ABILITY_SLOT_PASS.getDisplayName()));

        return ItemStack.builder(Material.IRON_BARS)
                .customName(miniMessage.deserialize("<!italic><medium_gold>Ability Slot Requirements"))
                .lore(lore)
                .build();
    }
}