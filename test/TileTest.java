import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class to check each tile is initialized correctly
 */
public class TileTest {

    /**
     * Test that a tile has the correct letter
     */
    @Test
    public void testGetLetter(){
        Tile tile= new Tile('b', 3);
        assertEquals('B', tile.getLetter());
    }

    /**
     * Test that a tile has the correct points
     */
    @Test
    public void testGetPoints(){
        Tile tile = new Tile('e', 1);
        assertEquals(1, tile.getPoints());
    }

    /**
     * Test that the toString is correct
     */
    @Test
    public void testToString(){
        Tile tile= new Tile('b', 3);
        assertEquals("B(3)", tile.toString());
    }

    /**
     * Test that a new blank shows '?' and is worth 0, and a normal tile is not blank
     */
    @Test
    public void testCreateBlank() {
        Tile blank = Tile.createBlank();
        assertTrue(blank.isBlank());
        assertEquals('?', blank.getLetter());
        assertEquals(0, blank.getPoints());
        assertFalse(new Tile('A', 1).isBlank());
    }

    /**
     * Test that a blank given a letter shows that letter, is still worth 0 and is still a blank
     */
    @Test
    public void testAssignLetter() {
        Tile played = Tile.createBlank().assignLetter('e');
        assertEquals('E', played.getLetter());
        assertEquals(0, played.getPoints());
        assertTrue(played.isBlank());
    }

    /**
     * Test that only blanks can be given a letter, and only A to Z
     */
    @Test
    public void testAssignLetterErrors() {
        assertThrows(IllegalStateException.class, () -> new Tile('A', 1).assignLetter('B'));
        assertThrows(IllegalArgumentException.class, () -> Tile.createBlank().assignLetter('3'));
    }
}