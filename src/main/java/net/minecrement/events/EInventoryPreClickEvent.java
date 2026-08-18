package net.minecrement.events;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.items.BookHandler;
import net.minestom.server.component.DataComponents;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;
import net.minecrement.Main;

/**
 * Handles inventory clicks: opens the ritual book when it is clicked, and otherwise cancels clicks in
 * any inventory not tagged as a custom GUI (so vanilla inventory manipulation is blocked while custom
 * menus handle their own clicks).
 */
public class EInventoryPreClickEvent implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EInventoryPreClickEvent() {
        register();
    }

    @Override
    public void register() {

        Main.getGlobalEventHandler().addListener(InventoryPreClickEvent.class, event -> {
            ItemStack book = BookHandler.getRitualBook();
            ItemStack clickedItem = event.getClickedItem();
            if (book.equals(clickedItem)) {
                event.setCancelled(true);
                BookHandler.openBook(event.getPlayer());
            }

            Boolean isCustom = event.getInventory().getTag(Tag.Boolean("custom"));
            if (isCustom == null) isCustom = false;
            if (isCustom) return;
            event.setCancelled(true);
        });
    }

}
