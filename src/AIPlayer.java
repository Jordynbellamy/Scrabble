/**
 * AI player class
 */
public class AIPlayer extends  Player{

    /**
     * Creates an Ai player with the given name
     *
     * @param name the player's name
     */
    public AIPlayer(String name) {
        super(name);
    }

    /**
     * Return whether the player is AI or not
     * @return true because the player is AI
     */
    @Override
    public boolean isAI() {
        return true;
    }
}
