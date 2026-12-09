/**
 * Thrown when a board file is missing or doesn't describe a valid board.
 *
 * @author Kosi Chukwuezi
 */
public class BoardFormatException extends Exception {
    private static final long serialVersionUID = 1L;

    /** @param message what was wrong with the board file */
    public BoardFormatException(String message) {
        super(message);
    }
}