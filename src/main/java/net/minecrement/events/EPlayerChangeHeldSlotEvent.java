package net.minecrement.events;

import net.minecrement.abilities.AbilityHandler;
import net.minecrement.abilities.PickaxeAbility;
import net.minecrement.abilities.pickaxeabilities.FortuneAbility;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerChangeHeldSlotEvent;
import net.minecrement.Main;
import net.minecrement.playerdata.PlayerData;

import java.time.Duration;

/**
 * Repurposes hotbar slot changes as ability activations: selecting slots 1-6 triggers the ability
 * equipped in that slot, then the held slot is forced back to 0. The held-slot change itself is
 * cancelled so the player never actually leaves slot 0.
 */
public class EPlayerChangeHeldSlotEvent implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EPlayerChangeHeldSlotEvent() {
        register();
    }

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(PlayerChangeHeldSlotEvent.class, event -> {
            event.setCancelled(true);

            Player player = event.getPlayer();

            if (event.getNewSlot() >= 1 && event.getNewSlot() <= 6) {
                PickaxeAbility ability = AbilityHandler.getEquipped(player, event.getNewSlot());

                if (ability != null) {
                    AbilityHandler.useAbility(player, ability);
                }
            }

            event.setNewSlot((byte) 0);

            MinecraftServer.getSchedulerManager().buildTask(() -> {
                PlayerData.updateTemporaryData(player);
            }).delay(Duration.ofMillis(100)).schedule();
        });
    }

}
