import java.util.List;

/** Picks the move the AI player should make this turn. */
public interface AIStrategy {
    /** @return a legal move, or null if no move is available */
    Move chooseMove(Board board, List<Tile> rack);
}
