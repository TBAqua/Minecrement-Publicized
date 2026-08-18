package net.minecrement.commands;

import io.github.ad417.BreakInfinity.BigDouble;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.abilities.AbilityHandler;
import net.minecrement.items.ItemHandler;
import net.minecrement.playerdata.*;
import net.minecrement.runes.RuneHandler;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

import java.util.*;

/**
 * Admin command ({@code /data <player> <key> <action> [value] [mapValue]}) for inspecting and editing
 * any {@link PlayerDataKey} of an online player. It adapts the available actions and tab-completions
 * to the key's type — scalars support get/set/add/remove, lists support list/add/remove/clear and
 * maps support list/put/get/remove/clear — and applies the edit before refreshing the target's
 * derived stats. Restricted to ranks of weight 120 or higher.
 */
public class DataCommand extends Command {
    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the command's arguments, type-aware suggestion callbacks and syntaxes.
     */
    public DataCommand() {
        super("data");
        setCondition((sender, context) -> sender instanceof Player player
                && ((Rank) PlayerData.getData(player, PlayerDataKey.RANK)).getWeight() >= 120);
        setDefaultExecutor((sender, context) ->
                sender.sendMessage(miniMessage.deserialize("<x> <red>Usage: /data <player> <key> <action> [value] [mapValue]")));

        var targetArg   = ArgumentType.String("player");
        var keyArg      = ArgumentType.String("key");
        var actionArg   = ArgumentType.String("action");
        var valueArg    = ArgumentType.String("value");
        var mapValueArg = ArgumentType.String("mapValue");

        targetArg.setSuggestionCallback((s, c, sug) ->
                MinecraftServer.getConnectionManager().getOnlinePlayers()
                        .forEach(p -> sug.addEntry(new SuggestionEntry(p.getUsername()))));

        keyArg.setSuggestionCallback((s, c, sug) ->
                Arrays.stream(PlayerDataKey.values())
                        .forEach(k -> sug.addEntry(new SuggestionEntry(k.name()))));

        actionArg.setSuggestionCallback((s, c, sug) -> {
            try {
                Class<?> type = PlayerDataKey.valueOf(c.get(keyArg)).getClazz();
                List<String> actions;
                if (type == BigDouble.class || Number.class.isAssignableFrom(type)) {
                    actions = List.of("get", "set", "add", "remove");
                } else if (List.class.isAssignableFrom(type)) {
                    actions = List.of("list", "add", "remove", "clear");
                } else if (Map.class.isAssignableFrom(type)) {
                    actions = List.of("list", "put", "get", "remove", "clear");
                } else {
                    actions = List.of("get", "set");
                }
                actions.forEach(a -> sug.addEntry(new SuggestionEntry(a)));
            } catch (Exception ignored) {}
        });

        valueArg.setSuggestionCallback((s, c, sug) -> {
            try {
                PlayerDataKey<?> key = PlayerDataKey.valueOf(c.get(keyArg));
                String action = c.get(actionArg).toLowerCase();
                Class<?> type = key.getClazz();
                Player target = MinecraftServer.getConnectionManager().findOnlinePlayer(c.get(targetArg));

                if (Map.class.isAssignableFrom(type)) {
                    if (action.equals("put")) {
                        mapKeySuggestions(key, target).forEach(v -> sug.addEntry(new SuggestionEntry(v)));
                    } else if (action.equals("remove") || action.equals("get")) {
                        if (target != null) {
                            Map<?, ?> map = (Map<?, ?>) PlayerData.getData(target, key);
                            map.keySet().forEach(k -> sug.addEntry(new SuggestionEntry(k.toString())));
                        }
                    }
                } else if (List.class.isAssignableFrom(type)) {
                    if (action.equals("remove")) {
                        if (target != null) {
                            List<?> list = (List<?>) PlayerData.getData(target, key);
                            list.forEach(item -> sug.addEntry(new SuggestionEntry(item.toString())));
                        }
                    } else if (action.equals("add")) {
                        listValueSuggestions(key).forEach(v -> sug.addEntry(new SuggestionEntry(v)));
                    }
                } else if (type == BigDouble.class || Number.class.isAssignableFrom(type)) {
                    if (target != null) sug.addEntry(new SuggestionEntry(PlayerData.getData(target, key).toString()));
                    List.of("0", "1", "100", "1000").forEach(v -> sug.addEntry(new SuggestionEntry(v)));
                } else if (type == Rank.class) {
                    Arrays.stream(Rank.values()).forEach(r -> sug.addEntry(new SuggestionEntry(r.name())));
                } else if (type == Boolean.class) {
                    List.of("true", "false").forEach(v -> sug.addEntry(new SuggestionEntry(v)));
                }
            } catch (Exception ignored) {}
        });

        mapValueArg.setSuggestionCallback((s, c, sug) -> {
            try {
                PlayerDataKey<?> key = PlayerDataKey.valueOf(c.get(keyArg));
                if (key == PlayerDataKey.TREE_UPGRADES) {
                    List.of("1", "2", "3", "5", "10").forEach(v -> sug.addEntry(new SuggestionEntry(v)));
                } else if (key == PlayerDataKey.COOLDOWNS || key == PlayerDataKey.ACTIVE_ABILITIES) {
                    sug.addEntry(new SuggestionEntry("0"));
                } else if (key == PlayerDataKey.RUNES_OWNED) {
                    List.of("1.0", "2.0", "5.0", "10.0").forEach(v -> sug.addEntry(new SuggestionEntry(v)));
                } else {
                    List.of("1", "0").forEach(v -> sug.addEntry(new SuggestionEntry(v)));
                }
            } catch (Exception ignored) {}
        });

        addSyntax((s, c) -> handle(s, c.get(targetArg), c.get(keyArg), c.get(actionArg), c.get(valueArg), c.get(mapValueArg)),
                targetArg, keyArg, actionArg, valueArg, mapValueArg);
        addSyntax((s, c) -> handle(s, c.get(targetArg), c.get(keyArg), c.get(actionArg), c.get(valueArg), null),
                targetArg, keyArg, actionArg, valueArg);
        addSyntax((s, c) -> handle(s, c.get(targetArg), c.get(keyArg), c.get(actionArg), null, null),
                targetArg, keyArg, actionArg);
    }

    /**
     * Builds the map-key tab suggestions for a map-typed key: the well-known keys for that key
     * (tree upgrades, rune ids, ability ids) plus any keys the target already has stored.
     *
     * @param key    the map-typed data key
     * @param target the target player, or {@code null}
     * @return the suggested map keys
     */
    private List<String> mapKeySuggestions(PlayerDataKey<?> key, Player target) {
        List<String> out = new ArrayList<>();
        if (key == PlayerDataKey.TREE_UPGRADES) {
            Arrays.stream(TreeUpgrade.values()).forEach(u -> out.add(u.name()));
        } else if (key == PlayerDataKey.RUNES_OWNED) {
            RuneHandler.getOpenableRunes().forEach(or ->
                    RuneHandler.getRunesFromOpenableRune(or).forEach(r -> out.add(r.id())));
        } else if (key == PlayerDataKey.ACTIVE_ABILITIES || key == PlayerDataKey.COOLDOWNS) {
            AbilityHandler.getAll().forEach(a -> out.add(a.getID()));
        }
        if (target != null) {
            Map<?, ?> current = (Map<?, ?>) PlayerData.getData(target, key);
            current.keySet().forEach(k -> { String ks = k.toString(); if (!out.contains(ks)) out.add(ks); });
        }
        return out;
    }

    /**
     * Builds the value tab suggestions for adding to a list-typed key (talisman keys, ability ids).
     *
     * @param key the list-typed data key
     * @return the suggested values, or an empty list if the key has no known options
     */
    private List<String> listValueSuggestions(PlayerDataKey<?> key) {
        if (key == PlayerDataKey.TALISMANS) return ItemHandler.getAllTalismanKeys();
        if (key == PlayerDataKey.OWNED_ABILITIES || key == PlayerDataKey.EQUIPED_ABILITIES) {
            List<String> out = new ArrayList<>();
            AbilityHandler.getAll().forEach(a -> out.add(a.getID()));
            return out;
        }
        return List.of();
    }

    /**
     * Executes a data command: resolves the target and key, then applies the action. With no value it
     * handles get/list/clear; with a value it dispatches by the key's type (BigDouble, number, list,
     * map, boolean, enum or string) to add/remove/set/put/get, and refreshes the target's stats after
     * any change. Errors are reported back to the admin.
     *
     * @param sender      the admin running the command
     * @param targetName  the target player's name
     * @param keyName     the data key name
     * @param action      the action to perform
     * @param rawValue    the value argument, or {@code null}
     * @param rawMapValue the map-value argument (for {@code put}), or {@code null}
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void handle(CommandSender sender, String targetName, String keyName, String action,
                        String rawValue, String rawMapValue) {
        Player admin = (Player) sender;
        Player target = MinecraftServer.getConnectionManager().findOnlinePlayer(targetName);
        if (target == null) { admin.sendMessage(miniMessage.deserialize("<x> <red>Player not found!")); return; }

        PlayerDataKey dataKey;
        try {
            dataKey = PlayerDataKey.valueOf(keyName);
        } catch (IllegalArgumentException e) {
            admin.sendMessage(miniMessage.deserialize("<x> <red>Unknown key: " + keyName));
            return;
        }

        Object current = PlayerData.getData(target, dataKey);
        Class<?> type = dataKey.getClazz();
        action = action.toLowerCase();

        try {
            if (rawValue == null) {
                switch (action) {
                    case "get" -> admin.sendMessage(miniMessage.deserialize("<yellow>" + dataKey.name() + ": <white>" + current));
                    case "list" -> printCollection(admin, dataKey.name(), current);
                    case "clear" -> {
                        if (List.class.isAssignableFrom(type)) PlayerData.setData(target, dataKey, new ArrayList<>());
                        else if (Map.class.isAssignableFrom(type)) PlayerData.setData(target, dataKey, new HashMap<>());
                        else { admin.sendMessage(miniMessage.deserialize("<x> <red>'" + dataKey.name() + "' is not a collection.")); return; }
                        admin.sendMessage(miniMessage.deserialize("<green>Cleared <yellow>" + dataKey.name() + " <green>for " + target.getUsername()));
                        postUpdate(target);
                    }
                    default -> admin.sendMessage(miniMessage.deserialize("<x> <red>'" + action + "' requires a value."));
                }
                return;
            }

            Object result = null;
            boolean doSet = true;

            if (type == BigDouble.class) {
                BigDouble cur = (BigDouble) current;
                switch (action) {
                    case "get"    -> { admin.sendMessage(miniMessage.deserialize("<yellow>" + dataKey.name() + ": <white>" + cur)); doSet = false; }
                    case "add"    -> result = cur.add(new BigDouble(rawValue));
                    case "remove" -> result = cur.sub(new BigDouble(rawValue));
                    case "set"    -> result = new BigDouble(rawValue);
                    default -> throw new IllegalArgumentException("Unknown action: " + action);
                }
            } else if (Number.class.isAssignableFrom(type)) {
                if (action.equals("get")) { admin.sendMessage(miniMessage.deserialize("<yellow>" + dataKey.name() + ": <white>" + current)); return; }
                double d = switch (action) {
                    case "add"    -> ((Number) current).doubleValue() + Double.parseDouble(rawValue);
                    case "remove" -> ((Number) current).doubleValue() - Double.parseDouble(rawValue);
                    case "set"    -> Double.parseDouble(rawValue);
                    default -> throw new IllegalArgumentException("Unknown action: " + action);
                };
                if (type == Integer.class) result = (int) d;
                else if (type == Long.class) result = (long) d;
                else if (type == Float.class) result = (float) d;
                else result = d;
            } else if (List.class.isAssignableFrom(type)) {
                List<Object> list = new ArrayList<>((Collection<?>) current);
                switch (action) {
                    case "add"    -> list.add(rawValue);
                    case "remove" -> { if (!list.remove(rawValue)) admin.sendMessage(miniMessage.deserialize("<red>Entry not found: " + rawValue)); }
                    default -> throw new IllegalArgumentException("Unknown action for list: " + action);
                }
                result = list;
            } else if (Map.class.isAssignableFrom(type)) {
                Map<Object, Object> map = new HashMap<>((Map<?, ?>) current);
                switch (action) {
                    case "get" -> {
                        Object val = map.get(rawValue);
                        admin.sendMessage(miniMessage.deserialize("<yellow>" + dataKey.name() + "[<white>" + rawValue + "<yellow>]: <white>" + val));
                        doSet = false;
                    }
                    case "remove" -> {
                        if (map.remove(rawValue) == null)
                            admin.sendMessage(miniMessage.deserialize("<red>Key not found: " + rawValue));
                    }
                    case "put" -> {
                        if (rawMapValue == null) {
                            admin.sendMessage(miniMessage.deserialize("<x> <red>Usage: /data " + targetName + " " + keyName + " put <mapKey> <mapValue>"));
                            return;
                        }
                        map.put(rawValue, parseMapValue(rawMapValue, dataKey));
                    }
                    default -> throw new IllegalArgumentException("Unknown action for map: " + action);
                }
                result = map;
            } else if (type == Boolean.class) {
                result = Boolean.parseBoolean(rawValue);
            } else if (type != null && type.isEnum()) {
                result = Enum.valueOf((Class<Enum>) type, rawValue.toUpperCase());
            } else {
                result = rawValue;
            }

            if (doSet && result != null) {
                PlayerData.setData(target, dataKey, result);
                admin.sendMessage(miniMessage.deserialize("<green>Updated <yellow>" + dataKey.name() + " <green>for " + target.getUsername()));
                postUpdate(target);
            }
        } catch (Exception e) {
            admin.sendMessage(miniMessage.deserialize("<x> <red>Error: " + e.getMessage()));
        }
    }

    /**
     * Prints a value to the admin: a numbered list for lists, key→value lines for maps, or a single
     * line otherwise.
     *
     * @param admin   the admin to message
     * @param keyName the key name shown as a heading
     * @param value   the value to print
     */
    private void printCollection(Player admin, String keyName, Object value) {
        if (value instanceof List<?> list) {
            admin.sendMessage(miniMessage.deserialize("<yellow>" + keyName + " <gray>(" + list.size() + " items):"));
            for (int i = 0; i < list.size(); i++) {
                admin.sendMessage(miniMessage.deserialize("  <dark_gray>[" + i + "] <white>" + list.get(i)));
            }
        } else if (value instanceof Map<?, ?> map) {
            admin.sendMessage(miniMessage.deserialize("<yellow>" + keyName + " <gray>(" + map.size() + " entries):"));
            map.forEach((k, v) -> admin.sendMessage(miniMessage.deserialize("  <gray>" + k + " <dark_gray>→ <white>" + v)));
        } else {
            admin.sendMessage(miniMessage.deserialize("<yellow>" + keyName + ": <white>" + value));
        }
    }

    /**
     * Parses a raw map-value string into the type expected for a map key (Integer for tree upgrades,
     * Long for cooldowns/active abilities, BigDouble for owned runes), otherwise inferring a boolean,
     * number or plain string.
     *
     * @param raw the raw value
     * @param key the map-typed data key
     * @return the parsed value
     */
    private Object parseMapValue(String raw, PlayerDataKey<?> key) {
        try {
            if (key == PlayerDataKey.TREE_UPGRADES) return Integer.parseInt(raw);
            if (key == PlayerDataKey.COOLDOWNS || key == PlayerDataKey.ACTIVE_ABILITIES) return Long.parseLong(raw);
            if (key == PlayerDataKey.RUNES_OWNED) return new BigDouble(raw);
        } catch (NumberFormatException ignored) {}
        if (raw.equalsIgnoreCase("true")) return true;
        if (raw.equalsIgnoreCase("false")) return false;
        try { return raw.contains(".") ? Double.parseDouble(raw) : Integer.parseInt(raw); }
        catch (NumberFormatException ignored) {}
        return raw;
    }

    /**
     * Recomputes the target's derived stats and refreshes their inventory items after an edit.
     *
     * @param target the player whose state is refreshed
     */
    private void postUpdate(Player target) {
        PlayerData.updateTemporaryData(target);
        ItemHandler.updateInventoryItems(target);
    }
}
