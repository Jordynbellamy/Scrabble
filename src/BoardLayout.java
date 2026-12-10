import java.io.Serializable;

/**
 * A board's name and where its premium squares are, as read from an XML
 * board file by {@link BoardLoader}. Serializable so a saved game can
 * remember which board it was played on.
 *
 * @author Kosi Chukwuezi
 */
public class BoardLayout implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final PremiumSquare[][] squares;

    /**
     * Creates a layout. The grid is copied so later changes to the caller's
     * array don't affect the board.
     *
     * @param name    name shown to the player, e.g. "Standard"
     * @param squares 15x15 grid of premium squares, indexed [row][column]
     */
    public BoardLayout(String name, PremiumSquare[][] squares) {
        this.name = name;
        this.squares = new PremiumSquare[squares.length][];
        for (int r = 0; r < squares.length; r++) {
            this.squares[r] = squares[r].clone();
        }
    }

    /** @return the board's display name */
    public String getName() {
        return name;
    }

    /**
     * Returns the premium at a square.
     *
     * @param row zero-based row
     * @param col zero-based column
     * @return the premium square type at that position
     */
    public PremiumSquare getPremium(int row, int col) {
        return squares[row][col];
    }

    /** @return the board's name, so a JComboBox shows it */
    @Override
    public String toString() {
        return name;
    }
}