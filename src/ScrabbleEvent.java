/**
 * Event sent by the GameModel to its views whenever the game state changes.
 * It carries everything a view needs to show the game (the board, the players,
 * whose turn it is and whether the game is over), so views read the event
 * instead of asking the model.
 * @author Kosi Chukwuezi
 * @author Jordyn Bellamy
 */

import java.util.EventObject;
import java.util.List;

public class ScrabbleEvent extends EventObject {
    private final String message;
    private final Board board;
    private final List<Player> players;
    private final Player currentPlayer;
    private final boolean gameOver;
    private final List<Player> winners;

    /**
     * Creates an event for a change in the game.
     * @param model         the GameModel that changed
     * @param message       the error from the last move, or an empty string if it succeeded
     * @param board         the board after the change
     * @param players       every player, in turn order
     * @param currentPlayer the player whose turn it is now
     * @param gameOver      true if the game has ended
     * @param winners       the players with the highest score
     */
    public ScrabbleEvent(GameModel model, String message, Board board, List<Player> players,
                         Player currentPlayer, boolean gameOver, List<Player> winners) {
        super(model);
        this.message = message;
        this.board = board;
        this.players = List.copyOf(players);
        this.currentPlayer = currentPlayer;
        this.gameOver = gameOver;
        this.winners = List.copyOf(winners);
    }
    /**
     * Returns the message for this update.
     *
     * @return the reason the last move was rejected, or an empty string if it succeeded
     */
    public String getMessage() {
        return message;
    }

    /** @return the board after the change */
    public Board getBoard() {
        return board;
    }

    /** @return every player, in turn order */
    public List<Player> getPlayers() {
        return players;
    }

    /** @return the player whose turn it is now */
    public Player getCurrentPlayer() {
        return currentPlayer;
    }

    /** @return true if the game has ended */
    public boolean isGameOver() {
        return gameOver;
    }

    /** @return the players with the highest score (more than one if tied) */
    public List<Player> getWinners() {
        return winners;
    }
}
