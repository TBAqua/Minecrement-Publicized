package net.minecrement.npcs.dialogue;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.timer.TaskSchedule;

import java.util.List;

/**
 * Plays a sequence of dialogue lines to a player, each with a sound and a delay before the next, and
 * runs an optional callback when finished. Can be cancelled mid-sequence.
 */
public class DialogueSession {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    private final Player player;
    private final List<DialogueLine> lines;
    private final String prefix;
    private final Runnable onEnd;

    private int index = 0;
    private boolean cancelled = false;

    /**
     * @param player the player to show the dialogue to
     * @param lines  the dialogue lines
     * @param prefix a MiniMessage prefix prepended to each line
     * @param onEnd  a callback run after the last line, or {@code null}
     */
    public DialogueSession(Player player, List<DialogueLine> lines, String prefix, Runnable onEnd) {
        this.player = player;
        this.lines = lines;
        this.prefix = prefix;
        this.onEnd = onEnd;
    }

    /**
     * Begins playing the dialogue.
     */
    public void start() {
        next();
    }

    /**
     * Cancels the dialogue so no further lines (or the end callback) are played.
     */
    public void cancel() {
        cancelled = true;
    }

    /**
     * Sends the next line (or runs the end callback when exhausted) and schedules the following line.
     */
    private void next() {
        if (cancelled) return;

        if (index >= lines.size()) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }

        DialogueLine line = lines.get(index++);

        player.playSound(StaticSounds.HUMAN.getSound());
        player.sendMessage(miniMessage.deserialize(prefix + line.text()));

        MinecraftServer.getSchedulerManager().buildTask(this::next)
                .delay(TaskSchedule.seconds(line.delaySeconds()))
                .schedule();
    }
}