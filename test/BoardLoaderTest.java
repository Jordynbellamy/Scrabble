import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * Tests for custom boards.
 *
 * @author Kosi Chukwuezi
 */
public class BoardLoaderTest {

    @Test
    public void allBoardsLoad() throws BoardFormatException {
        assertTrue(BoardLoader.AVAILABLE_BOARDS.length >= 3);
        for (String key : BoardLoader.AVAILABLE_BOARDS) {
            assertEquals(PremiumSquare.DW, BoardLoader.load(key).getPremium(7, 7), key);
        }
    }

    @Test
    public void customBoardDiffersFromStandard() throws BoardFormatException {
        BoardLayout standard = BoardLoader.load("standard");
        BoardLayout diamond = BoardLoader.load("diamond");
        assertNotEquals(standard.getPremium(0, 3), diamond.getPremium(0, 3));
    }

    @Test
    public void gameUsesChosenBoard() throws BoardFormatException {
        BoardLayout cross = BoardLoader.load("cross");
        GameModel game = new GameModel(2, 0, cross);
        assertEquals("Cross", game.getBoard().getLayoutName());
        assertEquals(cross.getPremium(1, 1), game.getBoard().getPremium(1, 1));
    }

    @Test
    public void missingFileIsRejected() {
        assertThrows(BoardFormatException.class, () -> BoardLoader.load("does-not-exist"));
    }

    @Test
    public void invalidFileIsRejected() {
        String bad = "<board name=\"Bad\"><row>...</row></board>";
        assertThrows(BoardFormatException.class, () -> BoardLoader.parse(
                new ByteArrayInputStream(bad.getBytes(StandardCharsets.UTF_8))));
    }
}