import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for AI players: creating games with human and AI players, and how
 * AI turns are taken (legal moves, swapping, and falling back on illegal moves).
 *
 * @author Kosi Chukwuezi
 */
public class AIPlayerTest {
    @TempDir
    Path tempDir; // JUnit gives each test a fresh empty folder

    /** Tile bag that deals tiles in a fixed order so tests are repeatable. */
    private static class ScriptedTileBag extends TileBag {
        private final Deque<Tile> tiles = new ArrayDeque<>();

        ScriptedTileBag(String letters) {
            for (char letter : letters.toCharArray()) {
                tiles.addLast(new Tile(letter, new Scorer().getLetterValue(letter)));
            }
        }

        @Override
        public List<Tile> draw(int n) {
            List<Tile> drawn = new ArrayList<>();
            while (n-- > 0 && !tiles.isEmpty()) {
                drawn.add(tiles.removeFirst());
            }
            return drawn;
        }

        @Override
        public void returnTiles(List<Tile> returned) {
            tiles.addAll(returned);
        }

        @Override
        public int size() {
            return tiles.size();
        }
    }

    /**
     * Creates a game where the human starts with HELLOWR and the first AI with CATENDS.
     */
    private GameModel createGame(int humans, int ais, AIStrategy strategy) throws IOException {
        Path dictionary = tempDir.resolve("words.txt");
        Files.write(dictionary, Arrays.asList("HELLO", "CAT", "AT", "TEA", "HAT"));
        ScriptedTileBag bag = new ScriptedTileBag("HELLOWRCATENDS" + "A".repeat(60));
        return new GameModel(humans, ais, strategy, new Board(15, 15), bag,
                new WordList(dictionary), new Scorer());
    }

    @Test
    public void aiPlaysLegalMove() throws IOException {
        AIStrategy playCat = (board, rack) -> new Move("CAT", 7, 7, true);
        GameModel game = createGame(1, 1, playCat);
        game.passTurn(); // human passes, so it's the AI's turn
        assertTrue(game.playAITurn());

        assertEquals('C', game.getBoard().getTile(7, 7).getLetter());
        assertTrue(game.getPlayers().get(1).getScore() > 0);
        assertEquals(0, game.getCurrentPlayerIndex()); // back to the human
    }
    @Test
    public void gameCreatesHumansFirstThenAIs() throws IOException {
        GameModel game = createGame(1, 3, new PassStrategy());
        List<Player> players = game.getPlayers();
        assertEquals(4, players.size());
        assertFalse(players.get(0).isAI());
        for (int i = 1; i < 4; i++) {
            assertTrue(players.get(i).isAI());
            assertEquals(7, players.get(i).getRack().size());
        }
    }

    @Test
    public void playAITurnDoesNothingOnHumanTurn() throws IOException {
        GameModel game = createGame(1, 1, new PassStrategy());
        assertFalse(game.playAITurn());
        assertEquals(0, game.getCurrentPlayerIndex());
    }

    @Test
    public void aiSwapsWhenStrategyReturnsNull() throws IOException {
        GameModel game = createGame(1, 1, new PassStrategy());
        game.passTurn(); // human passes, so it's the AI's turn
        assertTrue(game.playAITurn());

        assertTrue(game.getBoard().isEmpty());
        assertEquals(0, game.getPlayers().get(1).getScore());
        assertEquals(7, game.getPlayers().get(1).getRack().size()); // swapped, still a full rack
        assertEquals(0, game.getCurrentPlayerIndex());
    }

    @Test
    public void aiFallsBackOnIllegalMove() throws IOException {
        AIStrategy badMove = (board, rack) -> new Move("ZZZ", 7, 7, true);
        GameModel game = createGame(1, 1, badMove);
        game.passTurn();
        assertTrue(game.playAITurn());

        assertTrue(game.getBoard().isEmpty());
        assertEquals(0, game.getPlayers().get(1).getScore());
        assertEquals(0, game.getCurrentPlayerIndex()); // turn still moved on
    }

    @Test
    public void fullRoundWithOneHumanAndThreeAIs() throws IOException {
        GameModel game = createGame(1, 3, new PassStrategy());
        game.passTurn();
        for (int i = 1; i <= 3; i++) {
            assertEquals(i, game.getCurrentPlayerIndex());
            assertTrue(game.playAITurn());
        }
        assertEquals(0, game.getCurrentPlayerIndex()); // back to the human
        assertFalse(game.isCurrentPlayerAI());
    }
}