
import java.util.List;

/**
 * Placeholder strategy that always passes. Used until the real AI
 * strategy is merged, so AI turns can be tested end to end.
 */
public class PassStrategy implements AIStrategy {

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