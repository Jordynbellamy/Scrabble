import java.util.List;

/**
 * Picks the move the AI player should make this turn.
 * @author Kosi Chukwuezi
 */
public interface AIStrategy {

    /**
     *
     * @param board what's on the board
     * @param rack what tiles the Ai has
     * @return Move, or null to mean "no move, pass or swap"
     */
    Move chooseMove(Board board, List<Tile> rack);
}
