package net.commandblockcraft.util;

public final class CommandWhitelist {

    private static final String[] ALLOWED_COMMANDS = {
        "give", "tp", "dim", "time", "tick", "weather", "locate"
    };

    private CommandWhitelist() {
    }

    public static boolean isAllowed(String command) {
        String trimmed = command.startsWith("/") ? command.substring(1) : command;
        String firstWord = trimmed.split("\\s+")[0].toLowerCase();
        for (String allowed : ALLOWED_COMMANDS) {
            if (firstWord.equals(allowed)) return true;
        }
        return false;
    }
}
