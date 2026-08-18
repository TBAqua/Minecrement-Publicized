package net.minecrement.events;

/**
 * Common contract for the game's event listeners. Each implementation registers its Minestom event
 * handlers in {@link #register()}, typically called from its constructor.
 */
public interface EventInterface {

    /**
     * Registers this listener's event handlers with the global event handler.
     */
    void register();

}
