package net.minecrement.punish;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecrement.util.CustomMiniMessage;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The selectable reasons in the punishment menu. Each reason defines its escalating durations and
 * punishment types per offense level, whether it triggers a full data wipe, and a pre-built menu item
 * describing it. Durations are parsed from a {@code :}-separated string of time tokens (e.g.
 * {@code "1d:7d:30d"}).
 */
public enum PunishReason {

    CHEATING_MINOR("1d:7d:30d", Material.IRON_SWORD, "Cheating (Minor)",
            "Flying, Kill-Aura, Speed, etc.", false,
            PunishmentType.BAN, PunishmentType.BAN, PunishmentType.BAN),

    CHEATING_MAJOR("7d:30d", Material.DIAMOND_SWORD, "Cheating (Major)",
            "Macroing, Significant Advantage Cheating", true,
            PunishmentType.BAN, PunishmentType.BAN),

    EXPLOITING_BUG_ABUSE("1d:7d:30d", Material.SPYGLASS, "Exploiting/Bug Abuse",
            "Duping, Exploiting Glitches, etc.", false,
            PunishmentType.BAN, PunishmentType.BAN, PunishmentType.BAN),

    MINOR_CHAT_INFRINGEMENT("0s:1d:7d", Material.PAPER, "Minor Chat Infringement",
            "Spamming, flooding, etc.", false,
            PunishmentType.WARN, PunishmentType.MUTE, PunishmentType.MUTE),

    MAJOR_CHAT_INFRINGEMENT("3d:7d:30d", Material.BOOK, "Major Chat Infringement",
            "Racism, Sexism, etc.", false,
            PunishmentType.MUTE, PunishmentType.MUTE),

    BOOSTING("7d:30d", Material.BEACON, "Boosting",
            "Using alts to boost.", false,
            PunishmentType.BAN, PunishmentType.BAN);

    private final MiniMessage MM = CustomMiniMessage.INSTANCE;

    private final List<Long> durations = new ArrayList<>();
    private final PunishmentType[] punishmentTypes;
    private final ItemStack item;
    private final boolean dataWipe;

    PunishReason(String times, Material material, String name, String examples, boolean dataWipe, PunishmentType... punishments) {
        String[] timeStrings = times.split(":");
        for (String timeStr : timeStrings) {
            this.durations.add(parseDuration(timeStr));
        }

        this.punishmentTypes = punishments;
        this.dataWipe = dataWipe;

        this.item = ItemStack.builder(material)
                .hideExtraTooltip()
                .customName(MM.deserialize("<!italic><red>" + name))
                .lore(buildLore(timeStrings, punishments, examples, dataWipe))
                .build();
    }

    /**
     * Builds the menu item's lore: the per-offense punishments, examples, and a data-wipe warning when
     * applicable.
     *
     * @param times    the per-offense duration tokens
     * @param types    the per-offense punishment types
     * @param examples the example-offenses text
     * @param dataWipe whether this reason wipes data
     * @return the lore lines
     */
    private List<net.kyori.adventure.text.Component> buildLore(String[] times, PunishmentType[] types, String examples, boolean dataWipe) {
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(MM.deserialize(""));
        lore.add(MM.deserialize("<!italic><red><bold>PUNISHMENTS"));

        for (int i = 0; i < times.length; i++) {
            String displayTime = times[i].replace("0s", "Warn").replace("d", "d Ban/Mute");
            String ordinal = (i == 0) ? "First" : (i == 1) ? "Second" : "Third";
            lore.add(MM.deserialize("<!italic><red>" + ordinal + " offense: <gray>" + times[i].replace("0s", "Warn")));
        }

        lore.add(MM.deserialize(""));
        lore.add(MM.deserialize("<!italic><yellow><bold>EXAMPLES"));
        lore.add(MM.deserialize("<!italic><white>" + examples));

        if (dataWipe) {
            lore.add(MM.deserialize(""));
            lore.add(MM.deserialize("<!italic><dark_red><bold>⚠ INCLUDES FULL DATA WIPE"));
        }

        return lore;
    }

    /**
     * Parses a duration token (e.g. {@code "7d"}, {@code "0s"} for a warn) into milliseconds.
     *
     * @param input the duration token
     * @return the duration in milliseconds (0 for a warn)
     */
    private long parseDuration(String input) {
        if (input.equals("0s")) return 0;
        long number = Long.parseLong(input.replaceAll("[^0-9]", ""));
        String unit = input.replaceAll("[0-9]", "").toLowerCase();

        return switch (unit) {
            case "s" -> TimeUnit.SECONDS.toMillis(number);
            case "m" -> TimeUnit.MINUTES.toMillis(number);
            case "h" -> TimeUnit.HOURS.toMillis(number);
            case "d" -> TimeUnit.DAYS.toMillis(number);
            case "w" -> TimeUnit.DAYS.toMillis(number * 7);
            case "mo" -> TimeUnit.DAYS.toMillis(number * 30);
            default -> throw new IllegalArgumentException("Unknown unit: " + unit);
        };
    }

    /**
     * @param offenseNumber the zero-based offense count (clamped to the available tiers)
     * @return the punishment duration in milliseconds for that offense level
     */
    public long getDuration(int offenseNumber) {
        int index = Math.min(offenseNumber, durations.size() - 1);
        return durations.get(index);
    }

    /**
     * @param offenseNumber the zero-based offense count (clamped to the available tiers)
     * @return the punishment type for that offense level
     */
    public PunishmentType getPunishmentType(int offenseNumber) {
        int index = Math.min(offenseNumber, punishmentTypes.length - 1);
        return punishmentTypes[index];
    }

    /**
     * @return whether issuing this reason wipes the target's data
     */
    public boolean isDataWipe() {
        return dataWipe;
    }

    /**
     * @return the menu item representing this reason
     */
    public ItemStack getItem() {
        return item;
    }

    /**
     * Resolves a clicked menu item back to its reason by material.
     *
     * @param item the clicked item
     * @return the matching reason, or {@code null} if none matches
     */
    public static PunishReason getReasonFromItem(ItemStack item) {
        if (item == null || item.isAir()) return null;

        for (PunishReason reason : values()) {
            if (reason.getItem().material() == item.material() &&
                    reason.getItem().material().equals(item.material())) {
                return reason;
            }
        }
        return null;
    }
}
