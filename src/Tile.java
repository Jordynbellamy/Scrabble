/**
 * Represents a single Scrabble letter tile with a letter and a point value.
 * @author Jordyn Bellamy
 */
import java.io.Serializable;

public class Tile implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final char BLANK = '?';
    private final char letter;
    private final int points;
    private final boolean blank;
    /**
     * Creates a normal (non-blank) tile with the given letter and point value.
     *
     * @param letter the letter on the tile
     * @param points the point value of the tile
     */
    public Tile(char letter, int points){
        this(letter, points, false);
    }
    /**
     * Creates a tile, which may be a blank.
     *
     * @param letter the letter on the tile, or BLANK for an unplayed blank
     * @param points the point value of the tile
     * @param blank  true if this is a blank tile
     */
    private Tile(char letter, int points, boolean blank) {
        this.letter = Character.toUpperCase(letter);
        this.points = points;
        this.blank = blank;
    }
    /**
     * Creates a new blank tile. It shows '?' and is worth 0 points.
     *
     * @return a blank tile
     */
    public static Tile createBlank() {
        return new Tile(BLANK, 0, true);
    }
    /**
     * Returns whether this is a blank tile, either still on a rack or already played.
     *
     * @return true if this tile is a blank
     */
    public boolean isBlank() {
        return blank;
    }
    /**
     * Makes the tile a played blank becomes. It shows the chosen letter,
     * is still worth 0 points and is still marked as a blank.
     *
     * @param letter the letter the blank stands for
     * @return a new blank tile showing that letter
     * @throws IllegalStateException if this tile is not a blank
     * @throws IllegalArgumentException if the letter is not A to Z
     */
    public Tile assignLetter(char letter) {
        if (!blank) {
            throw new IllegalStateException("Only a blank tile can be given a letter.");
        }
        char upper = Character.toUpperCase(letter);
        if (upper < 'A' || upper > 'Z') {
            throw new IllegalArgumentException("A blank must stand for a letter from A to Z.");
        }
        return new Tile(upper, 0, true);
    }
    /**
     * Returns the letter on this tile.
     *
     * @return the tile's uppercase letter
     */
    public char getLetter() {
        return letter;
    }
    /**
     * Returns the points on this tile.
     *
     * @return the tile's points
     */
    public int getPoints(){
        return points;
    }

    /**
     * Overriding the toString method
     * @return The string representation of letters and points
     */
    @Override
    public String toString(){
        return letter + "(" + points + ")";
    }

}
