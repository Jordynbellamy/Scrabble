import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.util.*;

/**
 * Test class to check games are saved and loaded correctly
 */
public class SaveLoadTest {

    /**
     * Makes a 2 player game where Player 1 has the tiles C ? T X X X X,
     * so the tests can play the word CAT using the blank as the A
     *
     * @return the game
     */
    private GameModel makeGame(){
        String letters = "C?TXXXX" + "SAAAAAA" + "EEEEEEEEEE";
        Scorer scorer = new Scorer();
        List<Tile> tiles = new ArrayList<>();

        //The bag draws from the end of its list, so the letters are added backwards
        for (int i = letters.length() - 1; i >= 0; i--) {
            char letter = letters.charAt(i);
            if (letter == '?') {
                tiles.add(Tile.createBlank());
            } else {
                tiles.add(new Tile(letter, scorer.getLetterValue(letter)));
            }
        }

        TileBag bag = new TileBag();
        bag.restoreTiles(tiles);
        return new GameModel(2, new Board(), bag, new WordList(), scorer);
    }

    /**
     * Test that a loaded game has the same board, score and turn as the saved game
     */
    @Test
    public void testSaveAndLoad() throws IOException {
        GameModel game = makeGame();
        game.playWord("8H", "CaT");
        File file = new File("testSaveAndLoad.scrabble");
        game.saveGame(file);
        GameModel loaded = GameModel.loadGame(file);
        file.delete();

        assertEquals('C', loaded.getBoard().getTile(7, 7).getLetter());
        assertEquals('T', loaded.getBoard().getTile(7, 9).getLetter());
        assertEquals(game.getPlayers().get(0).getScore(), loaded.getPlayers().get(0).getScore());
        assertEquals(game.getCurrentPlayerIndex(), loaded.getCurrentPlayerIndex());
    }

    /**
     * Test that both players' racks are the same after loading
     */
    @Test
    public void testRacksSaved() throws IOException {
        GameModel game = makeGame();
        File file = new File("testRacksSaved.scrabble");
        game.saveGame(file);
        GameModel loaded = GameModel.loadGame(file);
        file.delete();

        assertEquals(game.getPlayers().get(0).getRack().toString(), loaded.getPlayers().get(0).getRack().toString());
        assertEquals(game.getPlayers().get(1).getRack().toString(), loaded.getPlayers().get(1).getRack().toString());
    }

    /**
     * Test that a blank on the board keeps its letter and is still worth 0 after loading
     */
    @Test
    public void testBlankSaved() throws IOException {
        GameModel game = makeGame();
        game.playWord("8H", "CaT");
        File file = new File("testBlankSaved.scrabble");
        game.saveGame(file);
        GameModel loaded = GameModel.loadGame(file);
        file.delete();

        Tile blank = loaded.getBoard().getTile(7, 8);
        assertTrue(blank.isBlank());
        assertEquals('A', blank.getLetter());
        assertEquals(0, blank.getPoints());
    }

    /**
     * Test that undo still works after loading
     */
    @Test
    public void testUndoAfterLoad() throws IOException {
        GameModel game = makeGame();
        game.playWord("8H", "CaT");
        File file = new File("testUndoAfterLoad.scrabble");
        game.saveGame(file);
        GameModel loaded = GameModel.loadGame(file);
        file.delete();

        assertTrue(loaded.undo());
        assertNull(loaded.getBoard().getTile(7, 7));
    }

    /**
     * Test that a game that has ended is still over after loading
     */
    @Test
    public void testGameOverSaved() throws IOException {
        GameModel game = makeGame();
        //4 passes in a row end a 2 player game
        game.passTurn();
        game.passTurn();
        game.passTurn();
        game.passTurn();
        File file = new File("testGameOverSaved.scrabble");
        game.saveGame(file);
        GameModel loaded = GameModel.loadGame(file);
        file.delete();

        assertTrue(loaded.isGameOver());
    }

    /**
     * Test that views are not saved. A lambda view can't be saved,
     * so saveGame would throw an exception if it tried to save it
     */
    @Test
    public void testViewsNotSaved() {
        GameModel game = makeGame();
        game.addScrabbleView(event -> { });
        File file = new File("testViewsNotSaved.scrabble");

        assertDoesNotThrow(() -> game.saveGame(file));
        file.delete();
    }

    /**
     * Test that loading a file that doesn't exist throws an IOException
     */
    @Test
    public void testLoadMissingFile() {
        File file = new File("doesNotExist.scrabble");
        assertThrows(IOException.class, () -> GameModel.loadGame(file));
    }

    /**
     * Test that loading a file that isn't a saved game throws an IOException,
     * and the current game is not changed
     */
    @Test
    public void testLoadBadFile() throws IOException {
        GameModel game = makeGame();
        game.playWord("8H", "CaT");
        int score = game.getPlayers().get(0).getScore();

        File file = new File("testLoadBadFile.scrabble");
        FileWriter writer = new FileWriter(file);
        writer.write("this is not a saved game");
        writer.close();

        assertThrows(IOException.class, () -> GameModel.loadGame(file));
        file.delete();

        assertEquals(score, game.getPlayers().get(0).getScore());
        assertEquals('C', game.getBoard().getTile(7, 7).getLetter());
    }
}