import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Deterministic tests of Milestone 4 history, including all mutable game state. */
public class UndoRedoTest {
    @TempDir Path tempDir;

    /** Uses the real bag implementation with a predetermined draw order. */
    private TileBag bag(String order) {
        TileBag bag = new TileBag();
        List<Tile> tiles = new ArrayList<>();
        Scorer scorer = new Scorer();
        for (char c : order.toCharArray()) {
            tiles.add(c == '?' ? Tile.createBlank() : new Tile(c, scorer.getLetterValue(c)));
        }
        Collections.reverse(tiles); // TileBag draws from its final index.
        bag.restoreTiles(tiles);
        return bag;
    }

    private WordList words() throws IOException {
        Path file = Files.createTempFile(tempDir, "history-words", ".txt");
        Files.write(file, List.of("CAT", "CATS", "AT", "HAT", "HELLO"));
        return new WordList(file);
    }

    private GameModel game(TileBag bag) throws IOException {
        return new GameModel(2, new Board(), bag, words(), new Scorer());
    }

    private TileBag normalBag() {
        return bag("C?TXXXX" + "SAAAAAA" + "EEEEEEEEEEEEEEEEEEEEEEEE");
    }

    /** Captures observable state; lists compare tile identities as well as order. */
    private List<Object> state(GameModel model, TileBag bag) {
        List<Object> result = new ArrayList<>();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) result.add(model.getBoard().getTile(r,c));
        }
        for (Player p : model.getPlayers()) {
            result.add(p);
            result.add(p.getRack());
            result.add(p.getScore());
        }
        result.add(bag.snapshotTiles());
        result.add(model.getCurrentPlayerIndex());
        result.add(model.isGameOver());
        return result;
    }

    @Test void undoWordRestoresAllStateAndPremiumLayout() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        List<Object> initial = state(g,bag);
        Board board = g.getBoard(); PremiumSquare premium = board.getPremium(7,7);
        assertTrue(g.playWord("8H","CaT"),g.getLastError());
        assertTrue(g.getBoard().getTile(7,8).isBlank());
        assertTrue(g.canUndo()); assertFalse(g.canRedo());
        assertTrue(g.undo());
        assertEquals(initial,state(g,bag));
        assertSame(board,g.getBoard()); assertEquals(premium,board.getPremium(7,7));
        assertFalse(g.canUndo()); assertTrue(g.canRedo());
    }

    @Test void redoWordRestoresExactBlankScoreAndDrawnTiles() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        assertTrue(g.playWord("8H","CaT"),g.getLastError());
        List<Object> after = state(g,bag);
        assertTrue(g.undo()); assertTrue(g.redo());
        assertEquals(after,state(g,bag));
        assertTrue(g.getBoard().getTile(7,8).isBlank());
        assertEquals(0,g.getBoard().getTile(7,8).getPoints());
        assertFalse(g.canRedo()); assertTrue(g.canUndo());
    }

    @Test void multipleUndoRedoRestoresEachTurn() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        List<Object> a = state(g,bag);
        assertTrue(g.playWord("8H","CaT"),g.getLastError()); List<Object> b = state(g,bag);
        assertTrue(g.playWord("8H","CATS"),g.getLastError()); List<Object> c = state(g,bag);
        assertTrue(g.passTurn()); List<Object> d = state(g,bag);
        assertTrue(g.undo()); assertEquals(c,state(g,bag));
        assertTrue(g.undo()); assertEquals(b,state(g,bag));
        assertTrue(g.undo()); assertEquals(a,state(g,bag));
        assertFalse(g.undo());
        assertTrue(g.redo()); assertEquals(b,state(g,bag));
        assertTrue(g.redo()); assertEquals(c,state(g,bag));
        assertTrue(g.redo()); assertEquals(d,state(g,bag));
        assertFalse(g.redo());
    }

    @Test void successfulNewMoveClearsRedo() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        assertTrue(g.playWord("8H","CaT")); assertTrue(g.undo());
        assertTrue(g.canRedo()); assertTrue(g.passTurn());
        assertFalse(g.canRedo()); assertFalse(g.redo()); assertTrue(g.getBoard().isEmpty());
    }

    @Test void emptyHistoryChangesNothing() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        List<Object> before = state(g,bag);
        assertFalse(g.undo()); assertFalse(g.redo());
        assertEquals(before,state(g,bag));
    }

    @Test void rejectedMovesDoNotCreateOrClearHistory() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        assertFalse(g.playWord("1A","CaT")); assertFalse(g.canUndo());
        assertTrue(g.playWord("8H","CaT")); assertTrue(g.undo());
        List<Object> before = state(g,bag);
        assertFalse(g.playWord("1A","CaT")); assertFalse(g.exchangeTiles("ZZ"));
        assertFalse(g.canUndo()); assertTrue(g.canRedo());
        assertEquals(before,state(g,bag)); assertTrue(g.redo());
    }

    @Test void exchangeRestoresExactRackAndShuffledBagOrder() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        List<Object> before = state(g,bag);
        assertTrue(g.exchangeTiles("C?"),g.getLastError()); List<Object> after = state(g,bag);
        assertTrue(g.undo()); assertEquals(before,state(g,bag));
        assertTrue(g.redo()); assertEquals(after,state(g,bag));
    }

    @Test void undoPassAndRedoRestoreCurrentPlayer() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        assertTrue(g.passTurn()); assertEquals(1,g.getCurrentPlayerIndex());
        assertTrue(g.undo()); assertEquals(0,g.getCurrentPlayerIndex());
        assertTrue(g.redo()); assertEquals(1,g.getCurrentPlayerIndex());
    }

    @Test void undoScorelessGameOverRestoresScoresAndCounter() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        assertTrue(g.passTurn()); assertTrue(g.passTurn()); assertTrue(g.passTurn());
        List<Object> before = state(g,bag);
        assertTrue(g.passTurn()); assertTrue(g.isGameOver());
        List<Object> ended = state(g,bag);
        assertTrue(g.undo()); assertFalse(g.isGameOver()); assertEquals(before,state(g,bag));
        assertTrue(g.redo()); assertEquals(ended,state(g,bag));
        assertTrue(g.undo()); assertTrue(g.passTurn()); // counter was restored to 3
        assertTrue(g.isGameOver()); assertFalse(g.canRedo());
    }

    @Test void undoGoingOutRestoresRackAndFinalScores() throws IOException {
        TileBag bag = bag("PLAYERS" + "QZX");
        Path file = Files.createTempFile(tempDir,"end-words",".txt");
        Files.write(file,List.of("PLAYERS"));
        GameModel g = new GameModel(2,new Board(),bag,new WordList(file),new Scorer());
        List<Object> before = state(g,bag);
        assertTrue(g.playWord("8H","PLAYERS"),g.getLastError()); assertTrue(g.isGameOver());
        List<Object> after = state(g,bag);
        assertTrue(g.undo()); assertEquals(before,state(g,bag));
        assertTrue(g.redo()); assertEquals(after,state(g,bag));
    }

    @Test void viewsReceiveOneEventPerHistoryOperation() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        List<ScrabbleEvent> events = new ArrayList<>(); g.addScrabbleView(events::add);
        assertFalse(g.undo()); assertTrue(events.isEmpty());
        assertTrue(g.passTurn()); assertEquals(1,events.size());
        assertFalse(events.get(0).isHistoryNavigation()); assertTrue(events.get(0).canUndo());
        assertTrue(g.undo()); assertEquals(2,events.size());
        ScrabbleEvent undo = events.get(1);
        assertTrue(undo.isHistoryNavigation()); assertFalse(undo.canUndo()); assertTrue(undo.canRedo());
        assertSame(g.getCurrentPlayer(),undo.getCurrentPlayer()); assertEquals("",undo.getMessage());
        assertTrue(g.redo()); assertEquals(3,events.size());
        assertTrue(events.get(2).isHistoryNavigation()); assertFalse(events.get(2).canRedo());
    }

    @Test void aiTurnIsRecordedAndPlayerIdentitySurvives() throws IOException {
        TileBag bag = normalBag(); WordList words = words();
        GameModel g = new GameModel(1,1,new PassStrategy(),new Board(),bag,words,new Scorer());
        Player ai = g.getPlayers().get(1);
        assertTrue(g.passTurn()); assertSame(ai,g.getCurrentPlayer());
        List<Object> before = state(g,bag);
        assertTrue(g.playAITurn()); // PassStrategy exchanges while the bag has enough tiles.
        List<Object> after = state(g,bag);
        assertTrue(g.undo()); assertEquals(before,state(g,bag)); assertSame(ai,g.getCurrentPlayer());
        assertTrue(g.redo()); assertEquals(after,state(g,bag));
    }

    @Test void snapshotsDoNotAliasMutableCollections() throws IOException {
        TileBag bag = normalBag(); GameModel g = game(bag);
        Tile[][] copy = g.getBoard().snapshotTiles(); copy[7][7] = new Tile('A',1);
        assertNull(g.getBoard().getTile(7,7));
        List<Tile> bagCopy = bag.snapshotTiles(); int size=bag.size(); bagCopy.clear();
        assertEquals(size,bag.size());
    }
}
