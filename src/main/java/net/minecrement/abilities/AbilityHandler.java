package net.minecrement.abilities;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.pickaxeabilities.*;
import net.minecrement.challenges.ChallengeHandler;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.NumberFormatUtil;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;

import java.util.*;

/**
 * Central registry and runtime for pickaxe abilities. Holds every known ability, validates that a
 * player may activate one, applies the effect and tracks its active/cooldown windows.
 */
public class AbilityHandler {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;
    private static final Map<String, PickaxeAbility> ABILITIES = new HashMap<>();
    private static final PickaxeAbility EMPTY_ABILITY = new EmptyAbility();

    static {
        register(new FortuneAbility());
        register(new XPAbility());
        register(new LevelAbility());
        register(new CoinAbility());
        register(new ShardFinderAbility());
        register(new MiningSpeedAbility());
        register(new UltraSpeedAbility());
        register(new RuneBulkAbility());
        register(new RuneLuckAbility());
    }

    /**
     * Attempts to activate an ability for a player. The activation is rejected (with feedback) if the
     * player is in a challenge that blocks abilities, is already active, is on cooldown, or does not
     * own the ability. On success the active and cooldown timers are started and a task is scheduled
     * to clear the active state when the duration elapses.
     *
     * @param player  the player activating the ability
     * @param ability the ability being activated
     */
    public static void useAbility(Player player, PickaxeAbility ability) {

        if (ChallengeHandler.modifierActive(player, 1)) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You cannot use abilities during this challenge!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        Map<String, Long> cooldowns = PlayerData.getData(player, PlayerDataKey.COOLDOWNS);
        Map<String, Long> activeAbilities = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);

        long now = System.currentTimeMillis();
        long activeEnd = activeAbilities.getOrDefault(ability.getID(), 0L);
        long cooldownEnd = cooldowns.getOrDefault(ability.getID(), 0L);

        if (now < activeEnd) {
            String timeLeft = NumberFormatUtil.formatNormalTime(activeEnd - now);
            player.sendMessage(miniMessage.deserialize("<x> <red>You are already active for this ability for " + timeLeft + "!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        if (now < cooldownEnd) {
            String timeLeft = NumberFormatUtil.formatNormalTime(cooldownEnd - now);
            player.sendMessage(miniMessage.deserialize("<x> <red>You are on cooldown for this ability for " + timeLeft + "!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        List<String> ownedAbilities = PlayerData.getData(player, PlayerDataKey.OWNED_ABILITIES);

        if (!ownedAbilities.contains(ability.getID())) {
            player.sendMessage(miniMessage.deserialize("<x> <red>You do not own this ability!"));
            player.playSound(StaticSounds.ERROR.getSound());
            return;
        }

        boolean success = ability.use(player);

        if (success) {
            activeAbilities.put(ability.getID(), now + ability.getActiveDuration());
            cooldowns.put(ability.getID(), now + (long) (ability.getCooldown() * ChallengeHandler.abilityCooldownFactor(player)));

            PlayerData.setData(player, PlayerDataKey.ACTIVE_ABILITIES, activeAbilities);
            PlayerData.setData(player, PlayerDataKey.COOLDOWNS, cooldowns);

            Component name = ability.getIcon().get(DataComponents.CUSTOM_NAME);
            if (name == null) {
                name = miniMessage.deserialize(ability.getIcon().material().name());
            }

            player.sendMessage(
                    miniMessage.deserialize("<check> <green>You have activated your ")
                    .append(name)
                    .append(miniMessage.deserialize("<green>!"))
            );

            player.playSound(StaticSounds.SUCCESS.getSound());

            Component finalName = name;
            player.scheduler().buildTask(() -> {
                Map<String, Long> currentActive = PlayerData.getData(player, PlayerDataKey.ACTIVE_ABILITIES);
                currentActive.remove(ability.getID());

                PlayerData.setData(player, PlayerDataKey.ACTIVE_ABILITIES, currentActive);

                player.sendMessage(miniMessage.deserialize("<x> <red>Your ")
                        .append(finalName)
                        .append(miniMessage.deserialize(" <red>has worn off!")));
                player.playSound(StaticSounds.ERROR.getSound());

                PlayerData.updateTemporaryData(player);
            }).delay(java.time.Duration.ofMillis(ability.getActiveDuration())).schedule();
        }

    }

    /**
     * Registers an ability so it can be looked up by id. The id is stored upper-cased.
     *
     * @param ability the ability to register
     */
    public static void register(PickaxeAbility ability) {
        ABILITIES.put(ability.getID().toUpperCase(), ability);
    }

    /**
     * Looks up a registered ability by id, ignoring case.
     *
     * @param id the ability id
     * @return the matching ability, or {@code null} if none is registered under that id
     */
    public static PickaxeAbility get(String id) {
        return ABILITIES.get(id.toUpperCase());
    }

    /**
     * @return every registered ability
     */
    public static Collection<PickaxeAbility> getAll() {
        return ABILITIES.values();
    }

    /**
     * Returns the ability a player has equipped in a given slot. Slots are 1-indexed; an out-of-range
     * slot or an empty loadout yields the no-op {@link EmptyAbility}.
     *
     * @param player the player whose loadout is read
     * @param slot   the 1-based equipped slot
     * @return the equipped ability, or the empty ability when the slot holds nothing
     */
    public static PickaxeAbility getEquipped(Player player, int slot) {
        List<String> abilitiesStrings = PlayerData.getData(player, PlayerDataKey.EQUIPED_ABILITIES);

        if (abilitiesStrings == null || slot < 1 || slot > abilitiesStrings.size()) {
            return EMPTY_ABILITY;
        }

        String abilityId = abilitiesStrings.get(slot - 1);

        return get(abilityId);
    }

}
