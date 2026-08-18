package net.minecrement.commands;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.playerdata.PlayerData;
import net.minecrement.playerdata.PlayerDataKey;
import net.minecrement.playerdata.Rank;
import net.minecrement.playerdata.PlayerDataHandler;
import net.minecrement.punish.PunishHandler;
import net.minecrement.punish.Punishment;
import net.minecrement.punish.PunishReason;
import net.minecrement.punish.PunishmentType;
import net.minecrement.statics.StaticSounds;
import net.minecrement.util.CustomMiniMessage;
import net.minecrement.util.MojangUtil;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * {@code /punish <player>} (alias {@code /p}) — opens a menu-driven punishment workflow for a target
 * (online or looked up by name via Mojang). From the hub a staff member can issue a punishment —
 * choosing a {@link PunishReason} whose offense level determines the type and duration, optionally
 * wiping data and kicking on a ban — or browse and delete the target's punishment history. Restricted
 * to staff ranks (weight 100+).
 */
public class PunishCommand extends Command {

    private static final MiniMessage miniMessage = CustomMiniMessage.INSTANCE;

    /**
     * Registers the {@code /punish} command, its staff-rank condition and the player argument.
     */
    public PunishCommand() {
        super("punish", "p");

        setCondition((sender, context) -> {
            if (!(sender instanceof Player player)) return false;
            Rank rank = PlayerData.getData(player, PlayerDataKey.RANK);
            return rank.getWeight() >= 100;
        });

        setDefaultExecutor((sender, context) -> sender.sendMessage(miniMessage.deserialize("<x> <red>Invalid arguments for command!")));

        ArgumentString playerArg = ArgumentType.String("player");
        playerArg.setSuggestionCallback((sender, context, suggestion) -> {
            for (Player onlinePlayer : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                suggestion.addEntry(new SuggestionEntry(onlinePlayer.getUsername()));
            }
        });

        addSyntax((sender, context) -> {
            Player player = (Player) sender;
            String targetName = context.get(playerArg);

            Player onlineTarget = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(targetName);
            if (onlineTarget != null) {
                player.openInventory(getMainPunishmentInventory(player, onlineTarget.getUuid(), onlineTarget.getUsername()));
                return;
            }

            player.sendMessage(miniMessage.deserialize("<gray>Looking up player data..."));
            MojangUtil.getUUIDFromName(targetName).thenAccept(uuid -> {
                if (uuid == null) {
                    player.sendMessage(miniMessage.deserialize("<x> <red>Player not found in Mojang database!"));
                    return;
                }
                MinecraftServer.getSchedulerManager().buildTask(() -> player.openInventory(getMainPunishmentInventory(player, uuid, targetName))).schedule();
            });
        }, playerArg);
    }

    /**
     * Builds the punishment hub menu for a target, offering a "Punish" path and a "View History" path.
     *
     * @param player         the staff member
     * @param targetUUID     the target's UUID
     * @param targetUsername the target's name
     * @return the hub inventory
     */
    private static Inventory getMainPunishmentInventory(Player player, UUID targetUUID, String targetUsername) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Punish " + targetUsername);
        fillBorders(inventory);

        ItemStack punishItem = ItemStack.builder(Material.DIAMOND_AXE).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><red>Punish " + targetUsername)).build();
        inventory.setItemStack(11, punishItem);

        ItemStack historyItem = ItemStack.builder(Material.BOOK).hideExtraTooltip()
                .customName(miniMessage.deserialize("<!italic><red>View History of " + targetUsername)).build();
        inventory.setItemStack(15, historyItem);

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            ItemStack clicked = event.getClickedItem();
            if (clicked.equals(punishItem)) {
                player.openInventory(getPunishmentInventory(player, targetUUID, targetUsername));
            } else if (clicked.equals(historyItem)) {
                player.openInventory(getHistoryInventory(player, targetUUID, targetUsername));
            }
        });

        return inventory;
    }

    /**
     * Builds the reason-selection menu. Choosing a reason computes the offense level from the target's
     * history, issues the resulting punishment (wiping data and kicking on a ban as configured) and
     * notifies both staff and target.
     *
     * @param player         the staff member
     * @param targetUUID     the target's UUID
     * @param targetUsername the target's name
     * @return the reason-selection inventory
     */
    private static Inventory getPunishmentInventory(Player player, UUID targetUUID, String targetUsername) {
        Inventory inventory = new Inventory(InventoryType.CHEST_3_ROW, "Select Reason: " + targetUsername);
        fillBorders(inventory);

        for (PunishReason reason : PunishReason.values()) {
            inventory.addItemStack(reason.getItem());
        }

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            PunishReason reason = PunishReason.getReasonFromItem(event.getClickedItem());
            if (reason == null) return;

            List<Punishment> history = PunishHandler.getFullHistory(targetUUID);
            int offenseLevel = (int) history.stream().filter(p -> p.reason().equals(reason)).count();

            long durationMs = reason.getDuration(offenseLevel);
            PunishmentType type = reason.getPunishmentType(offenseLevel);
            long expiry = (durationMs == 0) ? -1 : System.currentTimeMillis() + durationMs;

            Punishment punishment = new Punishment(
                    targetUUID, targetUsername, expiry, reason,
                    player.getUuid(), player.getUsername(), type, UUID.randomUUID()
            );

            PunishHandler.addPunishment(punishment);

            if (reason.isDataWipe()) {
                PlayerDataHandler.wipePlayerData(targetUUID);
            }

            player.playSound(StaticSounds.UI_CLICK.getSound());
            player.sendMessage(miniMessage.deserialize("<green>Successfully punished <white>" + targetUsername + " <green>for <white>" + reason.name()
                    + (reason.isDataWipe() ? " <dark_red>(data wiped)" : "")));

            Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(targetUUID);
            if (target != null) {
                if (type == PunishmentType.BAN) {
                    String kickMsg = "<red>You have been banned!\nReason: " + reason.name()
                            + (reason.isDataWipe() ? "\n\n<dark_red>Your data has been wiped." : "");
                    target.kick(miniMessage.deserialize(kickMsg));
                } else {
                    target.sendMessage(miniMessage.deserialize("<red>You have been " + type.name().toLowerCase() + "ed for " + reason.name()));
                }
            }
            player.closeInventory();
        });

        return inventory;
    }

    /**
     * Builds the punishment-history menu. Each record shows its reason, type, issuer and time status,
     * and clicking one permanently removes that record (from active, history and disk).
     *
     * @param player         the staff member
     * @param targetUUID     the target's UUID
     * @param targetUsername the target's name
     * @return the history inventory
     */
    private static Inventory getHistoryInventory(Player player, UUID targetUUID, String targetUsername) {
        Inventory inventory = new Inventory(InventoryType.CHEST_6_ROW, "History: " + targetUsername);
        fillBorders(inventory);

        List<Punishment> history = PunishHandler.getFullHistory(targetUUID);

        for (Punishment p : history) {
            String timeDisplay = formatTime(p.unix());

            ItemStack item = ItemStack.builder(Material.PAPER)
                    .customName(miniMessage.deserialize("<!italic><red>" + p.reason().name()))
                    .lore(
                            miniMessage.deserialize("<!italic><gray>Type: <white>" + p.type().name()),
                            miniMessage.deserialize("<!italic><gray>Issuer: <white>" + p.issuerUsername()),
                            miniMessage.deserialize("<!italic><gray>Status: <white>" + timeDisplay),
                            miniMessage.deserialize(""),
                            miniMessage.deserialize("<!italic><yellow>Click to PERMANENTLY remove this record")
                    )
                    .set(Tag.String("punishment_id"), p.id().toString())
                    .build();
            inventory.addItemStack(item);
        }

        inventory.setTag(Tag.Boolean("custom"), true);

        inventory.eventNode().addListener(InventoryPreClickEvent.class, event -> {
            event.setCancelled(true);
            ItemStack clicked = event.getClickedItem();

            if (clicked.isAir() || !clicked.hasTag(Tag.String("punishment_id"))) return;

            String idString = clicked.getTag(Tag.String("punishment_id"));
            UUID punishmentId = UUID.fromString(idString);

            PunishHandler.removePunishment(targetUUID, punishmentId);

            player.playSound(StaticSounds.UI_CLICK.getSound());
            player.sendMessage(miniMessage.deserialize("<green>Successfully deleted punishment record <white>" + idString));

            player.closeInventory();
        });

        return inventory;
    }

    /**
     * Formats a punishment's expiry timestamp as a human-readable remaining-time string.
     *
     * @param unix the expiry epoch millis, or -1 for permanent/warn
     * @return a display string such as "Permanent/Warn", "Expired" or "1d 2h 3m left"
     */
    private static String formatTime(long unix) {
        if (unix == -1) return "Permanent/Warn";
        long millis = unix - System.currentTimeMillis();
        if (millis <= 0) return "Expired";

        long days = TimeUnit.MILLISECONDS.toDays(millis);
        long hours = TimeUnit.MILLISECONDS.toHours(millis) % 24;
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        sb.append(minutes).append("m left");
        return sb.toString();
    }

    /**
     * Fills the border slots of an inventory with non-interactive glass panes.
     *
     * @param inv the inventory to border
     */
    private static void fillBorders(Inventory inv) {
        ItemStack pane = ItemStack.builder(Material.GRAY_STAINED_GLASS_PANE)
                .set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of())).build();
        for (int i = 0; i < inv.getInnerSize(); i++) {
            if (i < 9 || i >= inv.getInnerSize() - 9 || i % 9 == 0 || i % 9 == 8) {
                inv.setItemStack(i, pane);
            }
        }
    }
}