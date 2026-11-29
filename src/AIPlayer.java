import java.util.List;

/**
 * AI player class
 */
public class AIPlayer extends  Player{
    private final AIStrategy strategy;

    /**
     * Creates an Ai player with the given name
     *
     * @param name the player's name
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
        return strategy.chooseMove(___, ___);
    }
}
