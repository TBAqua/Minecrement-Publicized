package net.minecrement.runes;

import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * A rune the player can open, which rolls one of its {@code possibleRunes} by weight. Carries the
 * cost to open it, the icon material and world position of its station, its glow colour and whether
 * it glows, and a sort order for menus.
 *
 * @param id            the unique openable-rune id
 * @param possibleRunes the runes this can roll into, weighted by each rune's weight
 * @param costCurrency  the currency key used to pay for an opening
 * @param costAmount    the amount of that currency required
 * @param material      the icon material
 * @param position      the world position of the rune station as {x, y, z}
 * @param glowColor     the glow colour
 * @param isGlowing     whether the station glows
 * @param order         the sort order in menus
 */
public record OpenableRune(
        String id,
        List<Rune> possibleRunes,
        String costCurrency,
        double costAmount,
        Material material,
        float[] position,
        NamedTextColor glowColor,
        boolean isGlowing,
        long order
) {}