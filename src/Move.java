/** A full word placement, using lowercase for newly placed blank tiles. */
public class Move {
    private final String word;
    private final int row;
    private final int col;
    private final boolean across;

    public Move(String word, int row, int col, boolean across) {
        this.word = word;
        this.row = row;
        this.col = col;
        this.across = across;
    }

    public String getWord() { return word; }
    public int getRow() { return row; }
    public int getCol() { return col; }
    public boolean isAcross() { return across; }
}
