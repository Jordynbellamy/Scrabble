import static org.junit.jupiter.api.Assertions.*;

import java.awt.*;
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
 * Milestone 1 and Milestone 2 GameModel integration tests.
 * These require the implemented Board (not its current placeholders),
 * Player from feature/tiles, and WordList and Scorer from the board branch.
 */
public class GameModelTest {
    @TempDir
    Path tempDir;

    private static class ScriptedTileBag extends TileBag {
        private final Deque<Tile> tiles = new ArrayDeque<>();

        ScriptedTileBag(String letters) {
            for (char letter : letters.toCharArray()) {
                if (letter == Tile.BLANK) {
                    tiles.addLast(Tile.createBlank());
                } else {
                    tiles.addLast(new Tile(letter, new Scorer().getLetterValue(letter)));
                }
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

    private GameModel createGame() throws IOException {
        Path dictionary = tempDir.resolve("words.txt");
        Files.write(dictionary, Arrays.asList("HELLO", "HELL", "HE", "LO", "CAT", "AT", "TEA", "HAT"));
        // P1 starts with HELLOWR; P2 with CATENDS; bag retains ample tiles.
        ScriptedTileBag bag = new ScriptedTileBag(
                "HELLOWRCATENDS" + "AAAAAAAAAAAAAAAAAAAA");
        return new GameModel(2, new Board(15, 15), bag,
                new WordList(dictionary), new Scorer());
    }

    /**
     * Creates a two player game with a chosen bag. Player 1 gets the first 7
     * letters, player 2 gets the next 7, and the rest stay in the bag.
     *
     * @param letters the tiles in the bag, in the order they are drawn ('?' is a blank)
     * @param words   the words in the test dictionary
     * @return the new game
     */
    private GameModel createGame(String letters, String... words) throws IOException {
        Path dictionary = tempDir.resolve("words.txt");
        Files.write(dictionary, Arrays.asList(words));
        return new GameModel(2, new Board(15, 15), new ScriptedTileBag(letters),
                new WordList(dictionary), new Scorer());
    }

    @Test
    public void supportsTwoToFourPlayers() throws IOException {
        GameModel game = createGame();
        assertEquals(2, game.getPlayers().size());
        assertEquals(7, game.getCurrentPlayer().getRack().size());
        assertThrows(IllegalArgumentException.class,
                () -> new GameModel(1, game.getBoard(), new TileBag(),
                        new WordList(tempDir.resolve("words.txt")), new Scorer()));
        assertThrows(IllegalArgumentException.class,
                () -> new GameModel(5, game.getBoard(), new TileBag(),
                        new WordList(tempDir.resolve("words.txt")), new Scorer()));
    }

    @Test
    public void invalidOpeningDoesNotChangeState() throws IOException {
        GameModel game = createGame();
        assertFalse(game.playWord("9H", "HELLO"));
        assertEquals(0, game.getCurrentPlayerIndex());
        assertEquals(0, game.getCurrentPlayer().getScore());
        assertNull(game.getBoard().getTile(8, 7));
    }

    @Test
    public void validOpeningPlacesTilesScoresAndAdvances() throws IOException {
        GameModel game = createGame();
        assertTrue(game.playWord("8H", "HELLO"), game.getLastError());
        assertEquals('H', game.getBoard().getTile(7, 7).getLetter());
        assertEquals('O', game.getBoard().getTile(7, 11).getLetter());
        assertEquals(18, game.getPlayers().get(0).getScore());
        assertEquals(1, game.getCurrentPlayerIndex());
        assertEquals(7, game.getPlayers().get(0).getRack().size());
    }

    @Test
    public void cannotReplayEntirelyExistingWord() throws IOException {
        GameModel game = createGame();
        assertTrue(game.playWord("8H", "HELLO"), game.getLastError());
        assertFalse(game.playWord("8H", "HELLO"));
        assertEquals(1, game.getCurrentPlayerIndex());
    }

    @Test
    public void rejectsUnownedLettersAndNonsense() throws IOException {
        GameModel game = createGame();
        assertFalse(game.playWord("8H", "ZZZZ"));
        assertFalse(game.playWord("8H", "HELLOW")); // not in test dictionary
        assertEquals(0, game.getCurrentPlayerIndex());
        assertEquals(0, game.getCurrentPlayer().getScore());
    }

    @Test
    public void passingRotatesWithoutScoring() throws IOException {
        GameModel game = createGame();
        game.passTurn();
        assertEquals(1, game.getCurrentPlayerIndex());
        game.passTurn();
        assertEquals(0, game.getCurrentPlayerIndex());
        assertEquals(0, game.getPlayers().get(0).getScore());
    }

    @Test
    public void exchangeUsesOwnedTilesAndEndsTurn() throws IOException {
        GameModel game = createGame();
        assertTrue(game.exchangeTiles("HE"), game.getLastError());
        assertEquals(1, game.getCurrentPlayerIndex());
        assertEquals(7, game.getPlayers().get(0).getRack().size());
        assertEquals(0, game.getPlayers().get(0).getScore());
    }

    @Test
    public void rejectsIllegalCoordinatesWithoutAdvancing() throws IOException {
        GameModel game = createGame();
        assertFalse(game.playWord("P8", "HELLO"));
        assertFalse(game.playWord("0H", "HELLO"));
        assertFalse(game.playWord("15N", "HELLO"));
        assertEquals(0, game.getCurrentPlayerIndex());
    }

    private static class RecordingView implements ScrabbleView{
        List<ScrabbleEvent> events = new ArrayList<>();

        @Override
        public void handleScrabbleUpdate(ScrabbleEvent e) {
            events.add(e);
        }
    }
    @Test
    public void validMoveNotifiesViews() throws IOException{
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        assertTrue(game.playWord("8H", "HELLO"), game.getLastError());
        assertEquals(1,view.events.size());
        assertSame(game,view.events.get(0).getSource());
        assertEquals("", view.events.get(0).getMessage());
    }
    @Test
    public void rejectedMoveNotifiesViews() throws IOException{
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        assertFalse(game.playWord("9H", "HELLO"));
        assertEquals(1, view.events.size());
        assertFalse(view.events.get(0).getMessage().isEmpty());
        assertEquals(game.getLastError(), view.events.get(0).getMessage());
    }

    @Test
    public void passNotifiesViews() throws IOException{
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        game.passTurn();
        assertEquals(1,view.events.size());
    }
    @Test
    public void exchangeNotifiesViews() throws  IOException{
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        assertTrue(game.exchangeTiles("HE"),game.getLastError());
        assertEquals(1,view.events.size());
    }

    /** The event carries the game state, so views don't need to ask the model */
    @Test
    public void eventCarriesGameState() throws IOException {
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        assertTrue(game.playWord("8H", "HELLO"), game.getLastError());

        ScrabbleEvent e = view.events.get(0);
        assertSame(game.getBoard(), e.getBoard());
        assertEquals('H', e.getBoard().getTile(7, 7).getLetter());
        assertEquals(game.getPlayers(), e.getPlayers());
        assertSame(game.getPlayers().get(1), e.getCurrentPlayer()); //Player 2's turn after the word
        assertFalse(e.isGameOver());
        assertEquals(game.getWinners(), e.getWinners());
    }

    /** refreshViews sends the current state without making a move */
    @Test
    public void refreshViewsSendsCurrentState() throws IOException {
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        game.refreshViews();

        assertEquals(1, view.events.size());
        assertEquals("", view.events.get(0).getMessage());
        assertSame(game.getCurrentPlayer(), view.events.get(0).getCurrentPlayer());
        assertEquals(0, game.getCurrentPlayerIndex()); //No move was made
    }

    /** When the game ends, the event says so and names the winner */
    @Test
    public void eventShowsGameOver() throws IOException {
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        for (int i = 0; i < 4; i++) {
            game.passTurn();
        }
        ScrabbleEvent last = view.events.get(view.events.size() - 1);
        assertTrue(last.isGameOver());
        assertEquals(game.getWinners(), last.getWinners());
    }

    @Test
    public void removedViewsIsNotNotified() throws IOException{
        GameModel game = createGame();
        RecordingView view = new RecordingView();
        game.addScrabbleView(view);
        game.removeScrabbleView(view);
        game.passTurn();
        assertTrue(view.events.isEmpty());
    }

    /**
     * Playing a word with a lowercase letter uses the blank as that letter.
     * The blank goes on the board showing the letter, worth 0 points.
     */
    @Test
    public void blankTileIsPlayedAsChosenLetter() throws IOException {
        GameModel game = createGame("C?TXXXX" + "AAAAAAA" + "EEEEEEE", "CAT");
        assertTrue(game.playWord("8H", "CaT"), game.getLastError());

        Tile blank = game.getBoard().getTile(7, 8);
        assertTrue(blank.isBlank());
        assertEquals('A', blank.getLetter());
        assertEquals(0, blank.getPoints());

        Player player1 = game.getPlayers().get(0);
        assertFalse(player1.hasLetters("?")); //The blank left the rack
        assertEquals(7, player1.getRack().size());
    }

    /**
     * The same word scores less when one of its letters is a blank,
     * because the blank is worth 0 points
     */
    @Test
    public void blankTileScoresLessThanRealTile() throws IOException {
        GameModel withBlank = createGame("C?TXXXX" + "AAAAAAA" + "EEEEEEE", "CAT");
        GameModel withoutBlank = createGame("CATXXXX" + "AAAAAAA" + "EEEEEEE", "CAT");
        assertTrue(withBlank.playWord("8H", "CaT"), withBlank.getLastError());
        assertTrue(withoutBlank.playWord("8H", "CAT"), withoutBlank.getLastError());

        int blankScore = withBlank.getPlayers().get(0).getScore();
        int realScore = withoutBlank.getPlayers().get(0).getScore();
        assertTrue(blankScore < realScore);
    }

    /** A lowercase letter is rejected if the player has no blank, and nothing changes */
    @Test
    public void blankRejectedWithoutBlankTile() throws IOException {
        GameModel game = createGame();
        assertFalse(game.playWord("8H", "HeLLO"));
        assertTrue(game.getLastError().contains("blank"));
        assertEquals(0, game.getCurrentPlayerIndex());
        assertNull(game.getBoard().getTile(7, 7));
    }

    /** A blank can be exchanged by typing ? */
    @Test
    public void blankCanBeExchanged() throws IOException {
        GameModel game = createGame("C?TXXXX" + "AAAAAAA" + "EEEEEEE", "CAT");
        assertTrue(game.exchangeTiles("?"), game.getLastError());
        assertFalse(game.getPlayers().get(0).hasLetters("?"));
        assertEquals(7, game.getPlayers().get(0).getRack().size());
    }

    /**
     * The game ends once every player has had two scoreless turns in a row.
     * Each player loses the value of the tiles left on their rack.
     */
    @Test
    public void gameEndsAfterScorelessTurns() throws IOException {
        GameModel game = createGame(); //P1 has HELLOWR (13 points), P2 has CATENDS (10 points)
        game.passTurn();
        game.passTurn();
        assertTrue(game.exchangeTiles("HE"), game.getLastError()); //Exchanging is scoreless too
        assertFalse(game.isGameOver());
        game.passTurn();
        assertTrue(game.isGameOver());

        int player1Rack = 0;
        for (Tile tile : game.getPlayers().get(0).getRack()) {
            player1Rack += tile.getPoints();
        }
        assertEquals(-player1Rack, game.getPlayers().get(0).getScore());
        assertEquals(-10, game.getPlayers().get(1).getScore());
    }

    /** A scoring word resets the count of scoreless turns */
    @Test
    public void scoringWordResetsScorelessTurns() throws IOException {
        GameModel game = createGame();
        game.passTurn();
        assertTrue(game.playWord("8H", "CAT"), game.getLastError());
        game.passTurn();
        game.passTurn();
        game.passTurn();
        assertFalse(game.isGameOver());
    }

    /**
     * When the bag is empty and a player uses all their tiles, the game ends.
     * That player gains the other players' leftover tile points.
     */
    @Test
    public void gameEndsWhenPlayerUsesAllTiles() throws IOException {
        //P1 gets PLAYERS, P2 gets Q, Z and X (28 points), and the bag is then empty
        GameModel game = createGame("PLAYERS" + "QZX", "PLAYERS");
        assertTrue(game.playWord("8H", "PLAYERS"), game.getLastError());

        assertTrue(game.isGameOver());
        Player player1 = game.getPlayers().get(0);
        Player player2 = game.getPlayers().get(1);
        assertEquals(-28, player2.getScore());
        assertTrue(player1.getScore() > 28);
        assertEquals(List.of(player1), game.getWinners());
    }

    /** No moves are allowed after the game is over */
    @Test
    public void noMovesAfterGameOver() throws IOException {
        GameModel game = createGame();
        for (int i = 0; i < 4; i++) {
            game.passTurn();
        }
        assertTrue(game.isGameOver());
        assertFalse(game.passTurn());
        assertFalse(game.exchangeTiles("HE"));
        assertFalse(game.playWord("8H", "CAT"));
        assertEquals("The game is over.", game.getLastError());
    }

    /** Tied players are both winners */
    @Test
    public void tiedPlayersAreBothWinners() throws IOException {
        GameModel game = createGame("AAAAAAA" + "AAAAAAA" + "EEEEEEE", "CAT");
        assertEquals(2, game.getWinners().size());
    }

}