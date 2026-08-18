package net.minecrement.ui.custom;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.stats.LevelHandler;
import net.minecrement.ui.InventoryGUI;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Opens the ability index, listing every pickaxe ability with its effect and unlock requirement.
 */
public class AbilityIndexGUI implements InventoryGUI {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and opens this menu.
     *
     * @param player the viewing player
     * @return the opened inventory
     */
    @Override
    public Inventory open(Player player) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, "Ability Index");

        ItemStack filler = ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, Set.of()))
                .customName(Component.empty())
                .build();

        for (int i = 0; i < inventory.getInnerSize(); i++) {
            int row = i / 9;
            int column = i % 9;
            if (row == 0 || row == 5 || column == 0 || column == 8) {
                inventory.setItemStack(i, filler);
            }
        }

        List<PickaxeAbility> sortedAbilities = new ArrayList<>(AbilityHandler.getAll());
        sortedAbilities.sort(Comparator.comparingDouble(PickaxeAbility::getRequiredLevel));

        int currentSlot = 10;
        for (PickaxeAbility ability : sortedAbilities) {
            while (currentSlot < 45 && (currentSlot % 9 == 0 || currentSlot % 9 == 8)) {
                currentSlot++;
            }

            if (currentSlot >= 45) break;

            ItemStack icon = ability.getIcon();
            List<Component> lore = new ArrayList<>(icon.get(DataComponents.LORE) != null ? icon.get(DataComponents.LORE) : List.of());

            lore.add(Component.empty());
            lore.add(miniMessage.deserialize("<!italic><gray>Unlocks at <level><gray>: " + LevelHandler.getLevelPrefix(ability.getRequiredLevel())));

            inventory.setItemStack(currentSlot, icon.withLore(lore));
            currentSlot++;
        }

        player.openInventory(inventory);
        return inventory;
    }
}