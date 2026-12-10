import java.util.List;
/**
 * A computer-controlled player. It has a name, score and rack like any player,
 * and uses an AIStrategy to pick its moves.
 *
 *   @author Kosi Chukwuezi
 *
 */
public class AIPlayer extends Player{
    private static final long serialVersionUID = 1L;
    private final AIStrategy strategy;

    /**
     * Creates an Ai player with the given name
     *
     * @param name the player's name
     * @param strategy how this player pick their move
     */
    public AIPlayer(String name, AIStrategy strategy) {
        super(name);
        this.strategy = strategy;
    }
    /**
     * Return whether the player is AI or not
     * @return true because the player is AI
     */
    @Override
    public boolean isAI() {
        return true;
    }

    /**
     * Asks this player's strategy which move to make.
     *
     * @param board the current board
     * @return the chosen move, or null if there's no move
     */
    public Move chooseMove(Board board) {
        return strategy.chooseMove(board, getRack());
    }
}
