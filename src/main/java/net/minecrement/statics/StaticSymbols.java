package net.minecrement.statics;

/**
 * Unicode glyphs reused in chat and menu text, kept in one place so the same characters are used
 * everywhere they appear.
 */
public enum StaticSymbols {

    DOUBLE_ARROW_DIVIDER("»"),
    DIAMOND("◆"),
    SMILEY("☺");

    final String symbol;

    StaticSymbols(String symbol) {
        this.symbol = symbol;
    }

    /**
     * @return the glyph for this symbol
     */
    public String getSymbol() {
        return symbol;
    }

}
