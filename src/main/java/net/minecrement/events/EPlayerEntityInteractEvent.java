package net.minecrement.events;

import net.minecrement.npcs.ritual.RitualHuntNPC;
import net.minecrement.ui.custom.AbilityGUI;
import net.minecrement.ui.custom.ChallengeGUI;
import net.minecrement.ui.custom.ascensiongui.AscensionGUI;
import net.minecrement.ui.custom.prestigegui.PrestigeGUI;
import net.minecrement.ui.custom.transcensiongui.TranscensionGUI;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.tag.Tag;
import net.minecrement.Main;
import net.minecrement.ui.InventoryGUIHandler;
import net.minecrement.ui.custom.GearMerchantGUI;
import net.minecrement.ui.custom.RebirthGUI;

/**
 * Routes main-hand interactions with tagged NPC entities to the right action — opening the gear,
 * rebirth, prestige, ascension, transcension, challenges or abilities menus, or triggering a ritualist
 * NPC interaction — based on the entity's {@code id} tag.
 */
public class EPlayerEntityInteractEvent implements EventInterface {

    /**
     * Registers the listener on construction.
     */
    public EPlayerEntityInteractEvent() {
        register();
    }

    @Override
    public void register() {
        Main.getGlobalEventHandler().addListener(PlayerEntityInteractEvent.class, event -> {

            if (event.getHand() != PlayerHand.MAIN) return;

            String id = event.getTarget().getTag(Tag.String("id"));

            if (id == null) return;

            Player player = event.getPlayer();

            switch (id) {
                case "gear_merchant", "gear_merchant_2", "gear_merchant_3" -> InventoryGUIHandler.openGUI(player, new GearMerchantGUI());
                case "rebirth", "rebirth_2", "rebirth_3" -> InventoryGUIHandler.openGUI(player, new RebirthGUI());
                case "prestige", "prestige_2", "prestige_3" -> InventoryGUIHandler.openGUI(player, new PrestigeGUI());
                case "challenges" -> InventoryGUIHandler.openGUI(player, new ChallengeGUI());
                case "abilities" -> InventoryGUIHandler.openGUI(player, new AbilityGUI());
                case "ascension", "ascension_2" -> InventoryGUIHandler.openGUI(player, new AscensionGUI());
                case "transcension" -> InventoryGUIHandler.openGUI(player, new TranscensionGUI());
                case "ritualist" -> RitualHuntNPC.interactRitualist(player);
                case "ritualist2" -> RitualHuntNPC.interactRitualistSimGrass(player);
                default -> {}
            }
        });
    }

}
