import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Memento of the mutable state of one Scrabble game. Tile objects are immutable;
 * the arrays and lists containing them are copied so later turns cannot change
 * an earlier snapshot. The board layout, players and strategies are retained.
 *
 * @author Peculiar Ojediran
 */
final class GameState implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Tile[][] boardTiles;
    private final List<List<Tile>> racks;
    private final int[] scores;
    private final List<Tile> bagTiles;
    private final int currentPlayerIndex;
    private final int scorelessTurns;
    private final boolean gameOver;

    /** Captures all state that can change during a turn. */
    GameState(Board board, List<Player> players, TileBag bag,
              int currentPlayerIndex, int scorelessTurns, boolean gameOver) {
        boardTiles = board.snapshotTiles();
        racks = new ArrayList<>(players.size());
        scores = new int[players.size()];
        for (int i = 0; i < players.size(); i++) {
            racks.add(new ArrayList<>(players.get(i).getRack()));
            scores[i] = players.get(i).getScore();
        }
        bagTiles = bag.snapshotTiles();
        this.currentPlayerIndex = currentPlayerIndex;
        this.scorelessTurns = scorelessTurns;
        this.gameOver = gameOver;
    }

    /** Restores contents in place, preserving the board layout and player identities. */
    void restore(Board board, List<Player> players, TileBag bag) {
        if (players.size() != racks.size()) {
            throw new IllegalArgumentException("Snapshot belongs to a different game.");
        }
        board.restoreTiles(boardTiles);
        for (int i = 0; i < players.size(); i++) {
            players.get(i).restoreRackAndScore(racks.get(i), scores[i]);
        }
        bag.restoreTiles(bagTiles);
    }

    /** @return the player whose turn it was */
    int getCurrentPlayerIndex() { return currentPlayerIndex; }

    /** @return consecutive scoreless turns at capture time */
    int getScorelessTurns() { return scorelessTurns; }

    /** @return whether the captured game had ended */
    boolean isGameOver() { return gameOver; }
}
