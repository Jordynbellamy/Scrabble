import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests standard premium squares and move scoring for milestone 3. */
public class PremiumScoringTest {
    private Board board;
    private Scorer scorer;
    private char[][] before;
    private char[][] after;

    /** Creates separate original and candidate snapshots before each test. */
    @BeforeEach
    public void setUp() {
        board = new Board();
        scorer = new Scorer();
        before = new char[15][15];
        after = new char[15][15];
    }

    /** Checks the standard counts and reflection symmetry of every square. */
    @Test
    public void testStandardLayout() {
        int[] counts = new int[5];
        for (int row = 0; row < 15; row++) {
            for (int col = 0; col < 15; col++) {
                PremiumSquare premium = board.getPremium(row, col);
                counts[premium.ordinal()]++;
                assertEquals(premium, board.getPremium(14 - row, col));
                assertEquals(premium, board.getPremium(row, 14 - col));
                assertEquals(premium, board.getPremium(col, row));
            }
        }
        assertArrayEquals(new int[]{164, 24, 12, 17, 8}, counts);
        assertEquals(PremiumSquare.DW, board.getPremium(7, 7));
        assertEquals(PremiumSquare.TW, board.getPremium(0, 0));
        assertEquals(PremiumSquare.DL, board.getPremium(0, 3));
        assertEquals(PremiumSquare.TL, board.getPremium(1, 5));
    }

    /** Checks the labels displayed on empty GUI squares. */
    @Test
    public void testPremiumLabels() {
        assertEquals("DL", PremiumSquare.DL.getLabel());
        assertEquals("TL", PremiumSquare.TL.getLabel());
        assertEquals("DW", PremiumSquare.DW.getLabel());
        assertEquals("TW", PremiumSquare.TW.getLabel());
        assertEquals("", PremiumSquare.NORMAL.getLabel());
    }

    /** Doubles only the new C, so CAT scores 6 + 1 + 1. */
    @Test
    public void testDoubleLetter() {
        put(after, "CAT", 3, 0, true);
        assertEquals(8, scorer.calculateMoveScore(before, after, board));
    }

    /** Triples only the new C, so CAT scores 9 + 1 + 1. */
    @Test
    public void testTripleLetter() {
        put(after, "CAT", 1, 5, true);
        assertEquals(11, scorer.calculateMoveScore(before, after, board));
    }

    /** Doubles the whole word on a new double-word square. */
    @Test
    public void testDoubleWord() {
        put(after, "CAT", 1, 1, true);
        assertEquals(10, scorer.calculateMoveScore(before, after, board));
    }

    /** Triples the whole word on a new triple-word square. */
    @Test
    public void testTripleWord() {
        put(after, "CAT", 0, 0, true);
        assertEquals(15, scorer.calculateMoveScore(before, after, board));
    }

    /** Applies the double-letter square before the triple-word square. */
    @Test
    public void testLetterBeforeWord() {
        put(after, "CATS", 0, 0, true);
        assertEquals(21, scorer.calculateMoveScore(before, after, board));
    }

    /** Multiplies two triple-word squares, rather than adding them. */
    @Test
    public void testMultipleWordBonuses() {
        put(before, "ABCDEF", 0, 1, true);
        put(after, "AABCDEFA", 0, 0, true);
        assertEquals(144, scorer.calculateMoveScore(before, after, board));
    }

    /** Previously occupied premium squares do not activate again. */
    @Test
    public void testUsedPremiums() {
        put(before, "CAT", 0, 0, true);
        put(after, "CATS", 0, 0, true);
        assertEquals(7, scorer.calculateMoveScore(before, after, board));
    }

    /** Counts a new double-letter tile in both words it forms. */
    @Test
    public void testLetterBonusInCrosswords() {
        before[2][0] = after[2][0] = 'C';
        before[3][1] = after[3][1] = 'T';
        after[3][0] = 'A';
        assertEquals(8, scorer.calculateMoveScore(before, after, board));
    }

    /** Doubles both words made by a new tile on a double-word square. */
    @Test
    public void testWordBonusInCrosswords() {
        before[2][3] = after[2][3] = 'C';
        before[3][4] = after[3][4] = 'T';
        after[3][3] = 'A';
        assertEquals(12, scorer.calculateMoveScore(before, after, board));
    }

    /** Applies premiums to vertical words as well as horizontal words. */
    @Test
    public void testVerticalWord() {
        put(after, "CAT", 0, 3, false);
        assertEquals(8, scorer.calculateMoveScore(before, after, board));
    }

    /** Adds the bingo bonus after multiplying the word score. */
    @Test
    public void testBingoBonus() {
        put(after, "READING", 7, 4, true);
        assertEquals(68, scorer.calculateMoveScore(before, after, board));
    }

    /** A score preview cannot consume a premium or alter the snapshots. */
    @Test
    public void testPreviewDoesNotConsumePremium() {
        put(after, "CAT", 7, 6, true);
        assertEquals(10, scorer.calculateMoveScore(before, after, board));
        assertEquals(10, scorer.calculateMoveScore(before, after, board));
        assertEquals('\0', before[7][7]);
        assertTrue(board.isEmpty());
    }

    /** Scores zero when no tiles are added. */
    @Test
    public void testNoNewTiles() {
        assertEquals(0, scorer.calculateMoveScore(before, after, board));
    }

    /** Rejects attempts to replace a permanent tile on a premium square. */
    @Test
    public void testOverwriteRejected() {
        before[7][7] = 'A';
        after[7][7] = 'B';
        assertThrows(IllegalArgumentException.class,
                () -> scorer.calculateMoveScore(before, after, board));
    }

    /** Nonstandard board dimensions currently have ordinary squares. */
    @Test
    public void testNonstandardBoard() {
        assertEquals(PremiumSquare.NORMAL, new Board(5, 5).getPremium(0, 0));
        assertThrows(IllegalArgumentException.class, () -> board.getPremium(-1, 0));
    }

    /** A blank on TL stays zero while ordinary letters retain face values. */
    @Test
    public void testBlankOnTripleLetter() {
        put(after, "cAT", 1, 5, true);
        assertEquals(2, scorer.calculateMoveScore(before, after, board));
    }

    /** A blank on DW still doubles the other letters in its word. */
    @Test
    public void testBlankOnDoubleWord() {
        put(after, "cAT", 7, 7, true);
        assertEquals(4, scorer.calculateMoveScore(before, after, board));
    }

    /** A reused blank remains zero and cannot reactivate its old premium. */
    @Test
    public void testReusedBlank() {
        before[7][7] = after[7][7] = 'c';
        after[7][8] = 'A';
        after[7][9] = 'T';
        assertEquals(2, scorer.calculateMoveScore(before, after, board));
    }

    /** Two blanks form a valid zero-point word, including on a word premium. */
    @Test
    public void testAllBlankWord() {
        put(after, "at", 7, 7, true);
        assertEquals(0, scorer.calculateMoveScore(before, after, board));
    }

    /**
     * Places a word in a test snapshot without changing the game board.
     * @param cells snapshot to fill
     * @param word letters to place
     * @param row starting row
     * @param col starting column
     * @param across true for a horizontal word
     */
    private void put(char[][] cells, String word, int row, int col, boolean across) {
        for (int i = 0; i < word.length(); i++) {
            cells[row + (across ? 0 : i)][col + (across ? i : 0)] = word.charAt(i);
        }
    }
}
