package net.minecrement.playerdata;

/**
 * Purchasable account perks. Each pass carries a MiniMessage display name describing its bonus; the
 * actual effects are applied wherever the relevant stat or reward is calculated.
 */
public enum Pass {

    COIN_PASS("<light_gray>2x <coins> <light_gray>Pass"),
    REBIRTH_PASS("<light_gray>2x <rebirth> <light_gray>Pass"),
    PRESTIGE_PASS("<light_gray>1.5x <prestige> <light_gray>Pass"),
    ASCENSION_PASS("<light_gray>1.5x <ascension> <light_gray>Pass"),
    XP_PASS("<light_gray>2x <xp> <light_gray>Pass"),
    FORTUNE_PASS("<light_gray>2x <fortune> <light_gray>Pass"),
    MINING_SPEED_PASS("<light_gray>2x <mining_speed> <light_gray>Pass"),
    WALKSPEED_PASS("<light_gray>1.5x <walk_speed> <light_gray>Pass"),
    TALISMAN_LUCK_PASS("<light_gray>1.5x <talisman_luck> <light_gray>Pass"),
    ABILITY_SLOT_PASS("<light_gray>+1 <ability_slots> <light_gray>Pass"),
    PICKAXE_POWER_PASS("<light_gray>+1 <pickaxe_power> <light_gray>Pass"),
    RUNE_LUCK_PASS("<light_gray>2x <rune_luck> <light_gray>Pass"),
    RUNE_SPEED_PASS("<light_gray>2x <rune_speed> <light_gray>Pass"),
    RUNE_BULK_PASS("<light_gray>2x <rune_bulk> <light_gray>Pass"),
    RUNE_CLONE_PASS("<light_gray>2x <rune_clone> <light_gray>Pass"),
    TRANSCENSION_PASS("<light_gray>1.5x <transcension> <light_gray>Pass"),
    SINGULARITY_BONUS_PASS("<light_gray>2x <singularity> <light_gray>Pass"),
    PURIFICATION_PASS("<light_gray>2x <purification> <light_gray>Pass"),
    ENCHANT_SLOT_PASS("<light_gray>+1 <enchants> <light_gray>Slot Pass"),
    ENCHANT_OPTION_PASS("<light_gray>+1 <enchants> <light_gray>Option Pass"),
    MASTERY_XP_YIELD_PASS("<light_gray>2x <mastery_xp_yield> <light_gray>Pass"),
    TOKEN_YIELD_PASS("<light_gray>2x <token_yield> <light_gray>Pass");

    final String displayName;

    Pass(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return the MiniMessage display name describing this pass's bonus
     */
    public String getDisplayName() {
        return displayName;
    }

}
