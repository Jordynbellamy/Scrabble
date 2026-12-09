/** Letter and word multipliers for one board square.
 * @author Peculiar Odejiran
 * */

public enum PremiumSquare {
    NORMAL("", 1, 1), DL("DL", 2, 1), TL("TL", 3, 1), DW("DW", 1, 2), TW("TW", 1, 3);
    private final String label;
    private final int letterMultiplier;
    private final int wordMultiplier;
    /**
     * Creates a premium with its display label and multipliers.
     * @param label label shown on the board
     * @param letterMultiplier multiplier for a newly placed letter
     * @param wordMultiplier multiplier for an affected word
     */
    PremiumSquare(String label, int letterMultiplier, int wordMultiplier) {
        this.label = label;
        this.letterMultiplier = letterMultiplier;
        this.wordMultiplier = wordMultiplier;
    }
    /** @return the GUI label, or an empty string for an ordinary square */
    public String getLabel() { return label; }
    /** @return the multiplier applied to a new tile's value */
    public int getLetterMultiplier() { return letterMultiplier; }
    /** @return the multiplier applied to each word using this new tile */
    public int getWordMultiplier() { return wordMultiplier; }
    /**
     * Converts a character from a board file into a premium square.
     * The symbols are . (normal), d (DL), t (TL), D (DW) and T (TW).
     *
     * @param symbol the character from the board file
     * @return the matching premium square
     * @throws IllegalArgumentException if the character isn't one of the five symbols
     */
    public static PremiumSquare fromSymbol(char symbol) {
        switch (symbol) {
            case '.': return NORMAL;
            case 'd': return DL;
            case 't': return TL;
            case 'D': return DW;
            case 'T': return TW;
            default: throw new IllegalArgumentException("Unknown square type '" + symbol + "'");
        }
    }
}
