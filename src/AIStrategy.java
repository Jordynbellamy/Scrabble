import java.util.List;
import java.io.Serializable;

/**
 * Picks the move the AI player should make this turn. Strategies are
 * Serializable because each AIPlayer keeps one, and players are saved
 * with the game.
 * @author Kosi Chukwuezi
 */
public interface AIStrategy extends Serializable {

    /**
     *
     * @param board what's on the board
     * @param rack what tiles the Ai has
     * @return Move, or null to mean "no move, pass or swap"
     */
    Move chooseMove(Board board, List<Tile> rack);
}
