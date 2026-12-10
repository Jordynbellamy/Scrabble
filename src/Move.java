/**
 * The Ai's brain
 *  @author Kosi Chukwuezi
 */
public class Move {

    private final String word;
    private final int row;
    private final int col;
    private final boolean across;

    /**
     * Creates a move.
     *
     * @param word   the full word, including letters already on the board
     * @param row    zero-based starting row
     * @param col    zero-based starting column
     * @param across true for left to right, false for top to bottom
     */
    public Move(String word, int row, int col, boolean across) {
        this.word = word;
        this.row = row;
        this.col = col;
        this.across = across;
    }

    /**
     * @return the word
     */
    public String getWord() {
        return word;
    }
    /**
     * @return the row number
     */
    public int getRow() {
        return row;
    }
    /**
     * @return the column number
     */
    public int getCol() {
        return col;
    }
    /**
     * @return true for left to right, false for top to bottom
     */
    public boolean isAcross() {
        return across;
    }

}
