import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.io.ObjectOutputStream;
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
 * Milestone 4 tests for saving and loading a game with Java serialization.
 *
 * @author Jordyn Bellamy
 */
public class SaveLoadTest {
    @TempDir
    Path tempDir;

    /** A bag that deals tiles in a fixed order, so every test knows each rack. */
    private static class ScriptedTileBag extends TileBag {
        private static final long serialVersionUID = 1L;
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

    /** A view that counts updates. It is not Serializable, like a real Swing window. */
    private static class CountingView implements ScrabbleView {
        int updates = 0;

        @Override
        public void handleScrabbleUpdate(ScrabbleEvent e) {
            updates++;
        }
    }

    /**
     * Creates a two player game. Player 1 gets HELLOWR, player 2 gets CAT?NDS
     * (with a blank), and the next tiles in the bag are EIOUAEIOU...
     */
    private GameModel createGame() throws IOException {
        Path dictionary = tempDir.resolve("words.txt");
        Files.write(dictionary, Arrays.asList("HELLO", "HE", "CAT", "COT", "AT", "TEA", "HAT", "LO"));
        ScriptedTileBag bag = new ScriptedTileBag("HELLOWR" + "CAT?NDS" + "EIOUAEIOUAEIOUAEIOU");
        return new GameModel(2, new Board(15, 15), bag, new WordList(dictionary), new Scorer());
    }

    /** Saves a game to a new file in the temp folder and loads it back. */
    private GameModel saveAndLoad(GameModel game) throws IOException {
        File file = tempDir.resolve("game.scrabble").toFile();
        game.saveGame(file);
        return GameModel.loadGame(file);
    }

    /** @return each square of the board as text, e.g. "H(4)" or "c(0)*" for a blank, or "." if empty */
    private static List<String> describeBoard(Board board) {
        List<String> squares = new ArrayList<>();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Tile t = board.getTile(r, c);
                squares.add(t == null ? "." : t + (t.isBlank() ? "*" : ""));
            }
        }
        return squares;
    }

    /** @return each player's name, score and rack, in turn order */
    private static List<String> describePlayers(GameModel game) {
        List<String> players = new ArrayList<>();
        for (Player p : game.getPlayers()) {
            players.add(p.getName() + " " + p.getScore() + " " + p.getRack() + " AI=" + p.isAI());
        }
        return players;
    }

    @Test
    public void loadingGivesBackTheSameBoardScoresRacksAndTurn() throws IOException {
        GameModel game = createGame();
        assertTrue(game.playWord("8H", "HELLO"));

        GameModel loaded = saveAndLoad(game);

        assertNotSame(game, loaded);
        assertEquals(describeBoard(game.getBoard()), describeBoard(loaded.getBoard()));
        assertEquals(describePlayers(game), describePlayers(loaded));
        assertEquals(game.getCurrentPlayerIndex(), loaded.getCurrentPlayerIndex());
        assertEquals(1, loaded.getCurrentPlayerIndex());
        assertEquals(game.isGameOver(), loaded.isGameOver());
    }

    @Test
    public void loadedGameDrawsTheSameTilesFromTheBag() throws IOException {
        GameModel game = createGame();
        assertTrue(game.playWord("8H", "HELLO"));
        GameModel loaded = saveAndLoad(game);

        // Same move in both games: the bag must deal the same tiles to each
        assertTrue(game.playWord("H8", "HAT"));
        assertTrue(loaded.playWord("H8", "HAT"));

        assertEquals(describePlayers(game), describePlayers(loaded));
        assertEquals(describeBoard(game.getBoard()), describeBoard(loaded.getBoard()));
    }

    @Test
    public void loadedGameIsSeparateFromTheOriginal() throws IOException {
        GameModel game = createGame();
        assertTrue(game.playWord("8H", "HELLO"));
        GameModel loaded = saveAndLoad(game);
        List<String> boardBefore = describeBoard(game.getBoard());
        List<String> playersBefore = describePlayers(game);

        assertTrue(loaded.playWord("H8", "HAT"));

        assertEquals(boardBefore, describeBoard(game.getBoard()));
        assertEquals(playersBefore, describePlayers(game));
    }

    @Test
    public void blankTileKeepsItsLetterAndZeroPoints() throws IOException {
        GameModel game = createGame();
        assertTrue(game.passTurn()); // player 2 has the blank
        assertTrue(game.playWord("8H", "CoT")); // lowercase o = blank played as O

        GameModel loaded = saveAndLoad(game);

        Tile blank = loaded.getBoard().getTile(7, 8);
        assertTrue(blank.isBlank());
        assertEquals('O', blank.getLetter());
        assertEquals(0, blank.getPoints());
        assertFalse(loaded.getBoard().getTile(7, 7).isBlank());
    }

    @Test
    public void viewsAreNotSavedAndLoadedGameAcceptsNewViews() throws IOException {
        GameModel game = createGame();
        CountingView oldView = new CountingView();
        game.addScrabbleView(oldView); // not Serializable, so saving fails unless views are transient

        GameModel loaded = saveAndLoad(game);
        int oldUpdates = oldView.updates;
        CountingView newView = new CountingView();
        loaded.addScrabbleView(newView);
        assertTrue(loaded.playWord("8H", "HELLO"));

        assertEquals(1, newView.updates);
        assertEquals(oldUpdates, oldView.updates, "The old window must not hear about the loaded game");
    }

    @Test
    public void finishedGameStaysFinished() throws IOException {
        GameModel game = createGame();
        for (int i = 0; i < 4; i++) { // two scoreless rounds for two players ends the game
            assertTrue(game.passTurn());
        }
        assertTrue(game.isGameOver());

        GameModel loaded = saveAndLoad(game);

        assertTrue(loaded.isGameOver());
        assertEquals(describePlayers(game), describePlayers(loaded));
        assertFalse(loaded.passTurn());
    }

    @Test
    public void aiPlayerIsStillAnAIAndCanTakeItsTurn() throws IOException {
        Path dictionary = tempDir.resolve("words.txt");
        Files.write(dictionary, Arrays.asList("HELLO"));
        GameModel game = new GameModel(1, 1, new PassStrategy(), new Board(15, 15),
                new ScriptedTileBag("HELLOWRCATENDS" + "AEIOUAEIOUAEIOU"), new WordList(dictionary), new Scorer());
        assertTrue(game.passTurn()); // now it's the AI's turn

        GameModel loaded = saveAndLoad(game);

        assertTrue(loaded.isCurrentPlayerAI());
        assertTrue(loaded.playAITurn()); // the saved strategy still works
        assertEquals(0, loaded.getCurrentPlayerIndex());
    }

    @Test
    public void savingAgainReplacesTheOldSave() throws IOException {
        GameModel game = createGame();
        File file = tempDir.resolve("game.scrabble").toFile();
        game.saveGame(file);
        assertTrue(game.playWord("8H", "HELLO"));
        game.saveGame(file);

        GameModel loaded = GameModel.loadGame(file);

        assertEquals("H", String.valueOf(loaded.getBoard().getTile(7, 7).getLetter()));
        try (var files = Files.list(tempDir)) {
            assertTrue(files.noneMatch(p -> p.toString().endsWith(".tmp")), "No temporary files left behind");
        }
    }

    @Test
    public void savingToAFolderThatDoesNotExistThrows() throws IOException {
        GameModel game = createGame();
        File file = tempDir.resolve("missing-folder").resolve("game.scrabble").toFile();
        assertThrows(IOException.class, () -> game.saveGame(file));
    }

    @Test
    public void loadingAMissingFileThrows() {
        File file = tempDir.resolve("nothing-here.scrabble").toFile();
        IOException e = assertThrows(IOException.class, () -> GameModel.loadGame(file));
        assertTrue(e.getMessage().contains("Could not find"));
    }

    @Test
    public void loadingATextFileThrows() throws IOException {
        Path file = tempDir.resolve("notes.txt");
        Files.writeString(file, "This is not a saved game");
        IOException e = assertThrows(IOException.class, () -> GameModel.loadGame(file.toFile()));
        assertTrue(e.getMessage().contains("not a Scrabble save file"));
    }

    @Test
    public void loadingASaveOfSomethingElseThrows() throws IOException {
        Path file = tempDir.resolve("list.scrabble");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
            out.writeObject(new ArrayList<>(List.of("not", "a", "game")));
        }
        IOException e = assertThrows(IOException.class, () -> GameModel.loadGame(file.toFile()));
        assertTrue(e.getMessage().contains("not a Scrabble save file"));
    }

    @Test
    public void loadingACutOffSaveThrows() throws IOException {
        GameModel game = createGame();
        Path file = tempDir.resolve("game.scrabble");
        game.saveGame(file.toFile());
        byte[] bytes = Files.readAllBytes(file);
        Files.write(file, Arrays.copyOf(bytes, bytes.length / 2)); // half the file is lost

        IOException e = assertThrows(IOException.class, () -> GameModel.loadGame(file.toFile()));
        assertTrue(e.getMessage().contains("damaged"));
    }

    @Test
    public void failedLoadLeavesTheCurrentGameAlone() throws IOException {
        GameModel game = createGame();
        assertTrue(game.playWord("8H", "HELLO"));
        List<String> boardBefore = describeBoard(game.getBoard());
        List<String> playersBefore = describePlayers(game);
        Path badFile = tempDir.resolve("bad.scrabble");
        Files.writeString(badFile, "garbage");

        assertThrows(IOException.class, () -> GameModel.loadGame(badFile.toFile()));

        assertEquals(boardBefore, describeBoard(game.getBoard()));
        assertEquals(playersBefore, describePlayers(game));
        assertTrue(game.passTurn(), "The current game can still be played");
    }
}
