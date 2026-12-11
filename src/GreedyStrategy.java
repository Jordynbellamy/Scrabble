import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Searches full dictionary words in both directions and chooses the legal
 * placement with the highest immediate score. No live game state is changed.
 * Coordinates are zero-based. Lowercase new letters denote blank tiles.
 * The board and rack must remain stable during a search.
 * @author Peculiar Ojediran
 */
public final class GreedyStrategy implements AIStrategy {
    private static final long serialVersionUID = 1L;
    private static final int SIZE = Board.SIZE;
    private final WordList dictionary;
    private final Scorer scorer;
    private final List<String> words;

    /** Creates a strategy using the normal game dictionary and scorer. */
    public GreedyStrategy() { this(new WordList(), new Scorer()); }

    /** Allows the model and tests to supply the same dictionary and scorer. */
    public GreedyStrategy(WordList dictionary, Scorer scorer) {
        this.dictionary = Objects.requireNonNull(dictionary);
        this.scorer = Objects.requireNonNull(scorer);
        this.words = new ArrayList<>(dictionary.getWords());
        Collections.sort(words);
    }

    /** A scored candidate; compatible with Person 4's Move interface. */
    public static final class ScoredMove extends Move {
        private final int score;
        private ScoredMove(String word, int row, int col, boolean across, int score) {
            super(word, row, col, across);
            this.score = score;
        }
        /** @return immediate points awarded by the game scorer */
        public int getScore() { return score; }
    }

    private static final Comparator<ScoredMove> BEST_FIRST =
            Comparator.comparingInt(ScoredMove::getScore).reversed()
                    .thenComparing(m -> m.getWord().toUpperCase(Locale.ROOT))
                    .thenComparingInt(Move::getRow)
                    .thenComparingInt(Move::getCol)
                    .thenComparing(m -> !m.isAcross())
                    .thenComparing(Move::getWord);

    /** Returns null when no legal placement is found; otherwise the best move. */
    @Override
    public ScoredMove chooseMove(Board board, List<Tile> rack) {
        ScoredMove[] best = new ScoredMove[1];
        search(board, rack, move -> {
            if (best[0] == null || BEST_FIRST.compare(move, best[0]) < 0) best[0] = move;
        });
        return best[0];
    }

    /** Lists all legal candidates, highest score first, for tests and inspection. */
    public List<ScoredMove> generateLegalMoves(Board board, List<Tile> rack) {
        List<ScoredMove> moves = new ArrayList<>();
        search(board, rack, moves::add);
        moves.sort(BEST_FIRST);
        return Collections.unmodifiableList(moves);
    }

    private void search(Board board, List<Tile> rack, Consumer<ScoredMove> accept) {
        Objects.requireNonNull(board);
        Objects.requireNonNull(rack);
        if (rack.isEmpty()) return;
        char[][] before = new char[SIZE][SIZE];
        int[] counts = new int[26];
        int blanks = 0;
        for (Tile tile : rack) {
            if (tile.isBlank()) blanks++;
            else counts[tile.getLetter() - 'A']++;
        }
        int[] total = counts.clone();
        boolean opening = true;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Tile tile = board.getTile(r, c);
                if (tile == null) continue;
                opening = false;
                char letter = Character.toUpperCase(tile.getLetter());
                before[r][c] = tile.isBlank() ? Character.toLowerCase(letter) : letter;
                total[letter - 'A']++;
            }
        }
        boolean[][] anchors = new boolean[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                anchors[r][c] = opening ? r == SIZE / 2 && c == SIZE / 2
                        : occupied(before, r, c) || occupied(before, r-1, c)
                        || occupied(before, r+1, c) || occupied(before, r, c-1)
                        || occupied(before, r, c+1);
            }
        }
        // Precompute which letters may be inserted into every perpendicular word.
        int[][][] cross = new int[2][SIZE][SIZE];
        for (int d = 0; d < 2; d++) {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    if (!occupied(before, r, c)) cross[d][r][c] = crossMask(before, r, c, d == 0);
                }
            }
        }
        int[] used = new int[26];
        for (String word : words) {
            if (word.length() < 2 || word.length() > SIZE) continue;
            if (opening && word.length() > rack.size()) continue;
            Arrays.fill(used, 0);
            int missing = 0;
            for (int i = 0; i < word.length(); i++) {
                int letter = word.charAt(i) - 'A';
                if (++used[letter] > total[letter]) missing++;
            }
            if (missing > blanks) continue;
            for (int d = 0; d < 2; d++) {
                int dr = d == 0 ? 0 : 1, dc = d == 0 ? 1 : 0;
                for (int r = 0; r + dr * (word.length()-1) < SIZE; r++) {
                    for (int c = 0; c + dc * (word.length()-1) < SIZE; c++) {
                        if (occupied(before, r-dr, c-dc) ||
                                occupied(before, r+dr*word.length(), c+dc*word.length())) continue;
                        if (!plausible(word, r, c, dr, dc, before, anchors,
                                cross[d], counts, blanks, rack.size(), used)) continue;
                        // Enumerate every feasible real/blank assignment. A blank
                        // may be better on an ordinary square than on a premium.
                        char[] typed = word.toCharArray();
                        assign(typed, 0, r, c, dr, dc, before, counts, blanks, board, accept);
                    }
                }
            }
        }
    }

    /** Cheap legality checks, including rack multiplicity and cross words. */
    private boolean plausible(String word, int row, int col, int dr, int dc,
                              char[][] board, boolean[][] anchors, int[][] cross,
                              int[] counts, int blanks, int rackSize, int[] used) {
        Arrays.fill(used, 0);
        int newTiles = 0, shortage = 0;
        boolean touches = false;
        for (int i = 0; i < word.length(); i++) {
            int r = row + dr*i, c = col + dc*i;
            char ch = word.charAt(i);
            touches |= anchors[r][c];
            if (board[r][c] != 0) {
                if (Character.toUpperCase(board[r][c]) != ch) return false;
            } else {
                if (++newTiles > rackSize || newTiles > 7) return false;
                int index = ch - 'A';
                if ((cross[r][c] & (1 << index)) == 0) return false;
                if (++used[index] > counts[index] && ++shortage > blanks) return false;
            }
        }
        return touches && newTiles > 0;
    }

    /** Enumerates real and blank choices without consuming the actual rack. */
    private void assign(char[] typed, int i, int row, int col, int dr, int dc,
                        char[][] before, int[] counts, int blanks, Board board, Consumer<ScoredMove> accept) {
        if (i == typed.length) {
            char[][] after = new char[SIZE][];
            for (int r = 0; r < SIZE; r++) after[r] = before[r].clone();
            for (int j = 0; j < typed.length; j++) {
                int r = row + dr*j, c = col + dc*j;
                if (after[r][c] == 0) after[r][c] = typed[j];
            }
            int score;
            try {
                score = scorer.calculateMoveScore(before, after, board);
            } catch (IllegalArgumentException rejected) {
                // The same scorer is used by GameModel.playWord().
                return;
            }
            accept.accept(new ScoredMove(new String(typed), row, col, dr == 0, score));
            return;
        }
        int r = row + dr*i, c = col + dc*i;
        char letter = typed[i];
        if (before[r][c] != 0) {
            assign(typed, i+1, row, col, dr, dc, before, counts, blanks, board, accept);
            return;
        }
        int index = letter - 'A';
        if (counts[index] > 0) {
            counts[index]--;
            assign(typed, i+1, row, col, dr, dc, before, counts, blanks, board, accept);
            counts[index]++;
        }
        if (blanks > 0) {
            typed[i] = Character.toLowerCase(letter);
            assign(typed, i+1, row, col, dr, dc, before, counts, blanks-1, board, accept);
            typed[i] = letter;
        }
    }

    /** Letter mask for the perpendicular word through an empty square. */
    private int crossMask(char[][] board, int row, int col, boolean across) {
        int dr = across ? 1 : 0, dc = across ? 0 : 1;
        StringBuilder prefix = new StringBuilder(), suffix = new StringBuilder();
        for (int r = row-dr, c = col-dc; occupied(board,r,c); r -= dr, c -= dc)
            prefix.append(Character.toUpperCase(board[r][c]));
        prefix.reverse();
        for (int r = row+dr, c = col+dc; occupied(board,r,c); r += dr, c += dc)
            suffix.append(Character.toUpperCase(board[r][c]));
        if (prefix.length() == 0 && suffix.length() == 0) return (1 << 26) - 1;
        int mask = 0;
        for (char ch = 'A'; ch <= 'Z'; ch++) {
            if (dictionary.isValidWord(prefix.toString() + ch + suffix)) mask |= 1 << (ch-'A');
        }
        return mask;
    }

    private static boolean occupied(char[][] board, int r, int c) {
        return r >= 0 && r < SIZE && c >= 0 && c < SIZE && board[r][c] != 0;
    }
}
