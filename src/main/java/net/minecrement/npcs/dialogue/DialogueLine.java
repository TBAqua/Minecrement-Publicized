package net.minecrement.npcs.dialogue;

/**
 * A single line of NPC dialogue and how long to wait before the next line.
 *
 * @param text         the line's message text
 * @param delaySeconds the delay before the following line, in seconds
 */
public record DialogueLine(String text, long delaySeconds) {}