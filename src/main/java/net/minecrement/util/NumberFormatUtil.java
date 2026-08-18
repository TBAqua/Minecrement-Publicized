package net.minecrement.util;

import io.github.ad417.BreakInfinity.BigDouble;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.concurrent.TimeUnit;

/**
 * Number and time formatting helpers. Large values are abbreviated with K/M/B/T… suffixes (falling
 * back to scientific notation beyond the suffix table), suffixed strings can be parsed back into
 * doubles, and durations are rendered as human-readable {@code d/h/m/s} strings.
 */
public class NumberFormatUtil {

    private static final String[] SUFFIXES = {
            "", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No"
    };

    private static final DecimalFormat NO_DECIMALS = new DecimalFormat("0");
    private static final DecimalFormat TWO_DECIMALS = new DecimalFormat("0.##");

    static {
        NO_DECIMALS.setRoundingMode(RoundingMode.FLOOR);
        TWO_DECIMALS.setRoundingMode(RoundingMode.FLOOR);
    }

    private NumberFormatUtil() {}

    /**
     * Parses a possibly-suffixed or scientific-notation string (e.g. "1.5K", "2M", "3E10") into a
     * double, ignoring commas and case.
     *
     * @param input the string to parse
     * @return the parsed value, or 0 for null/empty/unparseable input
     */
    public static double parse(String input) {
        if (input == null || input.isEmpty()) return 0;

        input = input.toUpperCase().replace(",", "");
        String suffix = "";

        for (int i = SUFFIXES.length - 1; i > 0; i--) {
            if (input.endsWith(SUFFIXES[i].toUpperCase())) {
                suffix = SUFFIXES[i];
                input = input.substring(0, input.length() - suffix.length());
                break;
            }
        }

        try {
            if (input.contains("E")) return Double.parseDouble(input);

            double baseValue = Double.parseDouble(input);

            if (!suffix.isEmpty()) {
                int exponent = 0;
                for (int i = 0; i < SUFFIXES.length; i++) {
                    if (SUFFIXES[i].equalsIgnoreCase(suffix)) {
                        exponent = i;
                        break;
                    }
                }
                baseValue *= Math.pow(1000, exponent);
            }

            return baseValue;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Formats a {@link BigDouble} compactly with a magnitude suffix, or scientific notation beyond the
     * suffix table. NaN and infinities render as {@code "NaN"} and {@code "∞"}/{@code "-∞"}.
     *
     * @param value the value to format
     * @return the abbreviated string
     */
    public static String format(BigDouble value) {
        if (BigDouble.isNaN(value)) return "NaN";
        if (!BigDouble.isFinite(value)) return BigDouble.isPositiveInfinity(value) ? "∞" : "-∞";

        boolean negative = value.lt(0);
        BigDouble absVal = negative ? value.abs() : value;

        long exponent = absVal.getExponent();

        if (exponent < 3) {
            return format(value.toDouble());
        }

        int suffixIndex = (int) (exponent / 3);
        if (suffixIndex < SUFFIXES.length) {
            int scaledExp = (int) (exponent % 3);
            double scaled = absVal.getMantissa() * Math.pow(10, scaledExp);
            String formatted = TWO_DECIMALS.format(scaled);
            return negative ? "-" + formatted + SUFFIXES[suffixIndex] : formatted + SUFFIXES[suffixIndex];
        } else {
            String formatted = TWO_DECIMALS.format(absVal.getMantissa());
            String exp = String.format("%,d", exponent);
            return negative ? "-" + formatted + "e" + exp : formatted + "e" + exp;
        }
    }

    /**
     * Formats a double compactly with a magnitude suffix, or scientific notation beyond the suffix
     * table.
     *
     * @param value the value to format
     * @return the abbreviated string
     */
    public static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return String.valueOf(value);

        boolean negative = value < 0;
        value = Math.abs(value);

        if (value < 1000) {
            String formatted = TWO_DECIMALS.format(value);
            return negative ? "-" + formatted : formatted;
        }

        int exp = 0;
        double scaled = value;
        while (scaled >= 1000 && exp < SUFFIXES.length - 1) {
            scaled /= 1000;
            exp++;
        }

        if (exp < SUFFIXES.length && scaled < 1000) {
            String formatted = TWO_DECIMALS.format(scaled);
            return negative ? "-" + formatted + SUFFIXES[exp] : formatted + SUFFIXES[exp];
        } else {
            int e = (int) Math.log10(value);
            double s = value / Math.pow(10, e);
            if (s >= 10) { s /= 10; e++; }
            String formatted = TWO_DECIMALS.format(s);
            return negative ? "-" + formatted + "E" + e : formatted + "E" + e;
        }
    }

    /**
     * Formats a future timestamp as the remaining time until it (used for punishment expiries).
     *
     * @param unix the target epoch millis, or -1 for permanent/warn
     * @return a display string such as "Permanent/Warn", "Expired" or "1d 2h 3m left"
     */
    public static String formatTime(long unix) {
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
     * Formats a duration in milliseconds as a human-readable {@code d/h/m} string, falling back to
     * seconds for durations under a minute.
     *
     * @param millis the duration in milliseconds
     * @return the formatted duration (e.g. "1d 2h 3m", "45s", "0m")
     */
    public static String formatNormalTime(long millis) {
        if (millis <= 0) return "0m";

        long days = TimeUnit.MILLISECONDS.toDays(millis);
        long hours = TimeUnit.MILLISECONDS.toHours(millis) % 24;
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;
        long seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (days == 0 && hours == 0 && minutes == 0) sb.append(seconds).append("s");

        return sb.toString().trim();
    }
}