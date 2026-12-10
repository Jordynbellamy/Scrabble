
import java.util.List;

/**
 * Placeholder strategy that always passes,used  so AI turns can be tested end to end.
 *  @author Kosi Chukwuezi
 */

public class PassStrategy implements AIStrategy {
    private static final long serialVersionUID = 1L;

    /**
     * Always passes.
     *
     * @param board the current board (not used)
     * @param rack  the AI player's tiles (not used)
     * @return null, meaning no move
     */
    @Override
    public Move chooseMove(Board board, List<Tile> rack) {
        return null;
    }
}