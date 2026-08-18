package net.minecrement.npcs.dialogue;

import net.minestom.server.entity.Player;

import java.util.List;

/**
 * Convenience entry point for playing NPC dialogue: wraps a list of text lines (each with the same
 * delay) into a {@link DialogueSession} and starts it.
 */
public class DialogueHandler {

    /**
     * Builds and starts a dialogue session from plain text lines.
     *
     * @param player       the player to show the dialogue to
     * @param dialogue     the dialogue lines
     * @param delaySeconds the delay between lines, in seconds
     * @param prefix       a MiniMessage prefix prepended to each line
     * @param onEnd        a callback run after the last line, or {@code null}
     * @return the started session
     */
    public static DialogueSession dialogue(
            Player player,
            List<String> dialogue,
            long delaySeconds,
            String prefix,
            Runnable onEnd
    ) {
        List<DialogueLine> lines = dialogue.stream()
                .map(line -> new DialogueLine(line, delaySeconds))
                .toList();

        DialogueSession session = new DialogueSession(player, lines, prefix, onEnd);
        session.start();

        return session;
    }
}