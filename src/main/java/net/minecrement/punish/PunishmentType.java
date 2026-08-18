package net.minecrement.punish;

/**
 * The kinds of punishment that can be issued: a {@code BAN} blocks login, a {@code MUTE} blocks chat,
 * and a {@code WARN} is a recorded warning with no active effect.
 */
public enum PunishmentType {

    BAN,
    MUTE,
    WARN;

}
