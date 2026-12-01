import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Deterministic tests for legal move generation and greedy scoring. */
public class GreedyStrategyTest {
    @TempDir Path tempDir;
    private final Scorer scorer = new Scorer();

    private WordList dictionary(String... words) throws IOException {
        Path path = Files.createTempFile(tempDir, "words", ".txt");
        Files.write(path, Arrays.asList(words));
        return new WordList(path);
    }
    private List<Tile> rack(String letters) {
        List<Tile> result = new ArrayList<>();
        for (char ch : letters.toCharArray())
            result.add(ch == '?' ? Tile.createBlank() : new Tile(ch, scorer.getLetterValue(ch)));
        return result;
    }
    private void place(Board board, String letters, int row, int col, boolean across) {
        board.placeWord(rack(letters), row, col, across);
    }
    private boolean covers(Move m, int row, int col) {
        for (int i = 0; i < m.getWord().length(); i++) {
            if (m.getRow() + (m.isAcross() ? 0 : i) == row &&
                m.getCol() + (m.isAcross() ? i : 0) == col) return true;
        }
        return false;
    }
    private boolean at(Move m, String word, int r, int c, boolean across) {
        return m.getWord().equals(word) && m.getRow() == r && m.getCol() == c && m.isAcross() == across;
    }

    @Test void openingCoversCentreAndFits() throws IOException {
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT", "AT"), scorer);
        List<GreedyStrategy.ScoredMove> moves = ai.generateLegalMoves(new Board(), rack("CAT"));
        assertFalse(moves.isEmpty());
        for (Move m : moves) {
            assertTrue(covers(m,7,7));
            assertTrue(m.getRow() >= 0 && m.getCol() >= 0);
            assertTrue(m.getRow() + (m.isAcross() ? 0 : m.getWord().length()-1) < 15);
            assertTrue(m.getCol() + (m.isAcross() ? m.getWord().length()-1 : 0) < 15);
        }
    }
    @Test void highestScoreWinsAndBingoCounts() throws IOException {
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT", "REDACTS", "RED"), scorer);
        GreedyStrategy.ScoredMove m = ai.chooseMove(new Board(),rack("REDACTS"));
        assertNotNull(m);
        assertEquals("REDACTS",m.getWord());
        assertTrue(m.getScore() >= 60);
    }
    @Test void respectsRepeatedLetters() throws IOException {
        GreedyStrategy ai = new GreedyStrategy(dictionary("LETTER"),scorer);
        assertNull(ai.chooseMove(new Board(),rack("LETR")));
        assertNotNull(ai.chooseMove(new Board(),rack("LETTER")));
    }
    @Test void noLegalWordReturnsNull() throws IOException {
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT"),scorer);
        assertNull(ai.chooseMove(new Board(),rack("ZZZ")));
        assertNull(ai.chooseMove(new Board(),rack("")));
    }
    @Test void reusesBoardLettersAndRejectsConflicts() throws IOException {
        Board b = new Board(); place(b,"CAT",7,7,true);
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT","HAT","CATS"),scorer);
        List<GreedyStrategy.ScoredMove> moves = ai.generateLegalMoves(b,rack("HS"));
        assertTrue(moves.stream().anyMatch(m -> at(m,"CATS",7,7,true)));
        assertFalse(moves.stream().anyMatch(m -> at(m,"HAT",7,7,true)));
        assertFalse(moves.stream().anyMatch(m -> at(m,"CAT",7,7,true)));
    }
    @Test void rejectsDisconnectedMovesAndInvalidCrossWords() throws IOException {
        Board b = new Board(); place(b,"CAT",7,7,true);
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT","DOG"),scorer);
        List<GreedyStrategy.ScoredMove> moves = ai.generateLegalMoves(b,rack("DOG"));
        assertTrue(moves.isEmpty());
    }
    @Test void acceptsParallelPlayWhenCrossWordsAreValid() throws IOException {
        Board b = new Board(); place(b,"AT",7,7,true);
        GreedyStrategy ai = new GreedyStrategy(dictionary("AT","TO","TA"),scorer);
        assertFalse(ai.generateLegalMoves(b,rack("TO")).stream().anyMatch(m -> at(m,"TO",6,7,true)));
        GreedyStrategy ai2 = new GreedyStrategy(dictionary("AT","TO","TA","OT"),scorer);
        assertTrue(ai2.generateLegalMoves(b,rack("TO")).stream().anyMatch(m -> at(m,"TO",6,7,true)));
    }
    @Test void blankIsEncodedLowercaseAndScoresZero() throws IOException {
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT"),scorer);
        GreedyStrategy.ScoredMove m = ai.chooseMove(new Board(),rack("C?T"));
        assertNotNull(m); assertEquals("CaT",m.getWord());
        assertTrue(m.getScore() > 0);
        char[][] before = new char[15][15], after = new char[15][15];
        for (int i=0;i<3;i++) after[m.getRow()+(m.isAcross()?0:i)][m.getCol()+(m.isAcross()?i:0)] = m.getWord().charAt(i);
        assertEquals(scorer.calculateMoveScore(before,after,new Board()),m.getScore());
    }
    @Test void existingBlankRemainsZeroAndIsNotSpentAgain() throws IOException {
        Board b = new Board(); b.placeWord(Arrays.asList(Tile.createBlank().assignLetter('C'),new Tile('A',1),new Tile('T',1)),7,7,true);
        GreedyStrategy ai = new GreedyStrategy(dictionary("CATS"),scorer);
        GreedyStrategy.ScoredMove m = ai.generateLegalMoves(b,rack("S")).stream().filter(x -> at(x,"CATS",7,7,true)).findFirst().orElseThrow(AssertionError::new);
        char[][] before = new char[15][15], after = new char[15][15];
        before[7][7]='c'; before[7][8]='A'; before[7][9]='T';
        after[7][7]='c'; after[7][8]='A'; after[7][9]='T'; after[7][10]='S';
        assertEquals(scorer.calculateMoveScore(before,after,b),m.getScore());
        assertTrue(b.getTile(7,7).isBlank());
    }
    @Test void exploresAlternativeBlankAssignmentsOnRealPremiumSquares() throws IOException {
        Board board = new Board();
        place(board,"A",5,4,true);
        assertEquals(PremiumSquare.TL,board.getPremium(5,5));
        assertEquals(PremiumSquare.NORMAL,board.getPremium(5,6));
        GreedyStrategy ai = new GreedyStrategy(dictionary("AAA"),scorer);
        List<GreedyStrategy.ScoredMove> moves = ai.generateLegalMoves(board,rack("A?"));
        GreedyStrategy.ScoredMove realOnTriple = moves.stream()
                .filter(m -> at(m,"AAa",5,4,true)).findFirst().orElseThrow(AssertionError::new);
        GreedyStrategy.ScoredMove blankOnTriple = moves.stream()
                .filter(m -> at(m,"AaA",5,4,true)).findFirst().orElseThrow(AssertionError::new);
        assertEquals(4,realOnTriple.getScore());
        assertEquals(2,blankOnTriple.getScore());
        assertTrue(ai.chooseMove(board,rack("A?")).getScore() >= realOnTriple.getScore());
    }
    @Test void openingScoreUsesDoubleWordCentre() throws IOException {
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT"),scorer);
        GreedyStrategy.ScoredMove move = ai.chooseMove(new Board(),rack("CAT"));
        assertNotNull(move);
        assertEquals(10,move.getScore());
    }
    @Test void searchDoesNotMutateBoardOrRackAndTiesAreStable() throws IOException {
        Board b = new Board(); List<Tile> rack = rack("C?T");
        GreedyStrategy ai = new GreedyStrategy(dictionary("CAT","ACT"),scorer);
        Move first = ai.chooseMove(b,rack), second = ai.chooseMove(b,rack);
        assertNotNull(first); assertTrue(at(second,first.getWord(),first.getRow(),first.getCol(),first.isAcross()));
        assertTrue(b.isEmpty()); assertEquals(3,rack.size());
        assertEquals('?',rack.get(1).getLetter()); assertTrue(rack.get(1).isBlank());
    }
    @Test void modelAcceptsChosenBlankMoveAndAwardsSameScore() throws IOException {
        WordList words = dictionary("CAT");
        TileBag scripted = new TileBag() {
            int calls = 0;
            @Override public List<Tile> draw(int n) {
                if (calls++ == 0) return rack("C?TZZZZ");
                return rack("EEEEEEE".substring(0,Math.min(n,7)));
            }
        };
        GameModel model = new GameModel(2,new Board(),scripted,words,scorer);
        GreedyStrategy ai = new GreedyStrategy(words,scorer);
        GreedyStrategy.ScoredMove m = ai.chooseMove(model.getBoard(),model.getCurrentPlayer().getRack());
        assertNotNull(m); assertTrue(model.playWord(m.getWord(),m.getRow(),m.getCol(),m.isAcross()),model.getLastError());
        assertEquals(m.getScore(),model.getPlayers().get(0).getScore());
    }
}
