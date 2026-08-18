package net.minecrement.statics;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;

/**
 * Named, ready-to-play sounds used throughout the game (UI clicks, error/success cues, drop and
 * progression jingles). Centralising them here keeps sound keys and pitches consistent everywhere.
 */
public enum StaticSounds {

    ERROR(Sound.sound(Key.key("minecraft:block.note_block.bass"), Sound.Source.VOICE, 1.0f, 1.0f)),
    SUCCESS(Sound.sound(Key.key("minecraft:block.note_block.pling"), Sound.Source.VOICE, 1.0f, 2.0f)),
    XP_GAIN(Sound.sound(Key.key("minecraft:entity.experience_orb.pickup"), Sound.Source.VOICE, 1.0f, 2.0f)),
    UI_CLICK(Sound.sound(Key.key("minecraft:ui.button.click"), Sound.Source.VOICE, 1.0f, 1.0f)),
    ALERT(Sound.sound(Key.key("minecraft:block.note_block.banjo"), Sound.Source.VOICE, 1.0f, 1.0f)),
    UBER_RARE_DROP_SOUND(Sound.sound(Key.key("minecraft:entity.ender_dragon.growl"), Sound.Source.VOICE, 1.0f, 1.0f)),
    SHARD(Sound.sound(Key.key("minecraft:block.amethyst_block.break"), Sound.Source.VOICE, 1.0f, 1.0f)),
    SECRET(Sound.sound(Key.key("minecraft:entity.wither.spawn"), Sound.Source.VOICE, 1.0f, 1.0f)),
    ABILITY_OBTAIN(Sound.sound(Key.key("minecraft:block.piston.contract"), Sound.Source.VOICE, 1.0f, 1.0f)),
    EQUIP(Sound.sound(Key.key("minecraft:entity.horse.armor"), Sound.Source.VOICE, 1.0f, 1.0f)),
    UNEQUIP(Sound.sound(Key.key("minecraft:entity.horse.saddle"), Sound.Source.VOICE, 1.0f, 1.0f)),
    TROPHY(Sound.sound(Key.key("minecraft:block.trial_spawner.eject_item"), Sound.Source.VOICE, 1.0f, 1.0f)),
    LEVEL_UP(Sound.sound(Key.key("minecraft:entity.player.levelup"), Sound.Source.VOICE, 1.0f, 0f)),
    CHALLENGE_COMPLETE(Sound.sound(Key.key("minecraft:ui.toast.challenge_complete"), Sound.Source.VOICE, 0.5f, 2f)),
    RUNE_OPEN(Sound.sound(Key.key("minecraft:ui.stonecutter.take_result"), Sound.Source.VOICE, 0.2f, 2f)),
    PICKUP(Sound.sound(Key.key("minecraft:entity.item.pickup"), Sound.Source.VOICE, 1.0f, 1f)),
    MASTERY_LEVEL_UP(Sound.sound(Key.key("minecraft:block.sniffer_egg.plop"), Sound.Source.VOICE, 1.0f, 1f)),
    MASTERY_ALL_COMPLETE(Sound.sound(Key.key("minecraft:item.totem.use"), Sound.Source.VOICE, 1.0f, 1f)),
    HUMAN(Sound.sound(Key.key("minecraft:entity.villager.yes"), Sound.Source.VOICE, 1.0f, 1f));

    final Sound sound;

    StaticSounds(Sound sound) {
        this.sound = sound;
    }

    /**
     * @return the playable sound for this entry
     */
    public Sound getSound() {
        return sound;
    }

}
