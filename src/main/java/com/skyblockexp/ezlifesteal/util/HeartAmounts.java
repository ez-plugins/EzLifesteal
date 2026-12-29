package com.skyblockexp.ezlifesteal.util;

/**
 * Parses heart amounts typed into commands.
 */
public final class HeartAmounts {
    private HeartAmounts() {
    }

    /**
     * @throws NumberFormatException when the text is not a finite number; {@code NaN} and {@code Infinity} would
     *                               otherwise be stored as a heart count
     */
    public static double parse(String text) {
        final double value = Double.parseDouble(text);
        if (!Double.isFinite(value)) {
            throw new NumberFormatException("Not a finite number: " + text);
        }
        return value;
    }
}
