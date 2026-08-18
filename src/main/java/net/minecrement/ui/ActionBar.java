package net.minecrement.ui;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minestom.server.entity.Player;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the player's stat action bar. While opening runes it shows the rune stats (luck, bulk,
 * clone, speed and mastery yield); otherwise it shows the mining stats (mining speed, fortune, XP
 * yield, pickaxe power, walk speed, talisman luck, mastery and token yield). Values that can exceed
 * the double range are kept in BigDouble so a finite-but-huge value is never displayed as Infinity.
 */
public class ActionBar {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Builds and sends the player's stat action bar for their current context (rune-opening or mining).
     *
     * @param player the player to send the action bar to
     */
    public static void sendActionBar(Player player) {

        boolean hasTag = player.hasTag(Tag.Byte("opening_runes"));

        if (hasTag) {
            BigDouble runeLuck = PlayerData.getData(player, PlayerDataKey.RUNE_LUCK).floor();
            if (runeLuck.lt(1)) runeLuck = BigDouble.ONE;
            BigDouble runeBulk = PlayerData.getData(player, PlayerDataKey.RUNE_BULK).floor();
            if (runeBulk.lt(1)) runeBulk = BigDouble.ONE;
            double runeClone = Math.max(1, Math.floor(PlayerData.getData(player, PlayerDataKey.RUNE_CLONE)));
            double runeSpeed = Math.floor(PlayerData.getData(player, PlayerDataKey.RUNE_SPEED));
            BigDouble masteryXpYield = PlayerData.getData(player, PlayerDataKey.MASTERY_XP_YIELD);

            String divider = " <heavy_gray>|<reset> ";

            List<String> statStrings = new ArrayList<>();

            statStrings.add("<rune_luck:" + runeLuck + "><reset>");
            statStrings.add("<rune_bulk:" + runeBulk + "><reset>");
            statStrings.add("<rune_clone:" + runeClone + "><reset>");
            statStrings.add("<rune_speed:" + runeSpeed + "><reset>");
            statStrings.add("<mastery_xp_yield:" + masteryXpYield + "><reset>");
            StringBuilder finalStatString = new StringBuilder();

            for (String statString : statStrings) {
                finalStatString.append(statString).append(divider);
            }

            finalStatString = new StringBuilder(finalStatString.substring(0, finalStatString.length() - 22));

            player.sendActionBar(miniMessage.deserialize(finalStatString.toString()));
        } else {
            BigDouble miningSpeed = PlayerData.getData(player, PlayerDataKey.MINING_SPEED);
            BigDouble fortune = PlayerData.getData(player, PlayerDataKey.FORTUNE);
            BigDouble xpYield = PlayerData.getData(player, PlayerDataKey.XP_YIELD);
            long pickaxePower = PlayerData.getData(player, PlayerDataKey.PICKAXE_POWER);
            long walkSpeed = PlayerData.getData(player, PlayerDataKey.WALK_SPEED);
            BigDouble talismanLuck = PlayerData.getData(player, PlayerDataKey.TALISMAN_LUCK);
            BigDouble masteryXpYield = PlayerData.getData(player, PlayerDataKey.MASTERY_XP_YIELD);
            BigDouble tokenYield = PlayerData.getData(player, PlayerDataKey.TOKEN_YIELD);

            String divider = " <heavy_gray>|<reset> ";

            List<String> statStrings = new ArrayList<>();

            statStrings.add("<mining_speed:" + miningSpeed + "><reset>");
            statStrings.add("<fortune:" + fortune + "><reset>");
            statStrings.add("<xp_yield:" + xpYield + "><reset>");
            statStrings.add("<pickaxe_power:" + pickaxePower + "><reset>");
            statStrings.add("<walk_speed:" + walkSpeed + "><reset>");
            statStrings.add("<talisman_luck:" + talismanLuck + "><reset>");
            statStrings.add("<mastery_xp_yield:" + masteryXpYield + "><reset>");
            statStrings.add("<token_yield:" + tokenYield + "><reset>");

            StringBuilder finalStatString = new StringBuilder();

            for (String statString : statStrings) {
                finalStatString.append(statString).append(divider);
            }

            finalStatString = new StringBuilder(finalStatString.substring(0, finalStatString.length() - 22));

            player.sendActionBar(miniMessage.deserialize(finalStatString.toString()));
        }
        
    }
    
}
