package net.minecrement.util;

import net.minestom.server.MinecraftServer;

import java.util.Scanner;

/**
 * Reads commands typed into the server console on a background thread and executes any that are
 * registered server commands.
 */
public class ConsoleListener {

    /**
     * Starts the background thread that listens for and dispatches console input.
     */
    public static void start() {
        Scanner scanner = new Scanner(System.in);

        new Thread(() -> {
            while (true) {
                if (scanner.hasNextLine()) {
                    String line = scanner.nextLine();
                    handleCommand(line);
                }
            }
        }).start();
    }

    /**
     * Executes a console line as a server command if such a command exists.
     *
     * @param command the console input line
     */
    private static void handleCommand(String command) {
        if (MinecraftServer.getCommandManager().commandExists(command)) {
            MinecraftServer.getCommandManager().executeServerCommand(command);
        }
    }

}
