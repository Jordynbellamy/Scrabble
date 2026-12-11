import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Model for a Scrabble game with two to four players. Holds the board, tile bag,
 * players and turn order, enforces the rules, and notifies registered
 * views after every change. The whole game can be saved to a file and
 * loaded again.
 * @author Ojediran Peculiar
 * @author Kosi Chukwuezi
 * @author Jordyn Bellamy
 */
public class GameModel implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 4;
    private static final int RACK_SIZE = 7;
    private static final int SCORELESS_ROUNDS_TO_END = 2;
    private static final String GAME_OVER = "The game is over.";

    private final Board board;
    private final TileBag tileBag;
    private final WordList wordList;
    private final Scorer scorer;
    private final List<Player> players;
    private final java.util.Deque<GameState> undoStack = new java.util.ArrayDeque<>();
    private final java.util.Deque<GameState> redoStack = new java.util.ArrayDeque<>();
    private int currentPlayerIndex;
    private String lastError = "";
    private int scorelessTurns = 0;
    private boolean gameOver = false;
    /**
     * The windows showing this game. Transient so Swing windows are never
     * saved;
     */
    private transient List<ScrabbleView> views = new ArrayList<>();

    /**
     * Creates a game and deals seven tiles to each player.
     *
     * @param numPlayers number of players (2 through 4)
     */
    public GameModel(int numPlayers) {
        this(numPlayers, new Board(Board.SIZE, Board.SIZE), new TileBag(),
                new WordList(), new Scorer());
    }
    /**
     * Creates a game with a mix of human and AI players on the standard board.
     *
     * @param humanPlayers number of human players (at least 1)
     * @param aiPlayers    number of AI players (0 or more)
     */
    public GameModel(int humanPlayers, int aiPlayers) {
        this(humanPlayers, aiPlayers, (BoardLayout) null);
    }

    /**
     * Creates a game with a mix of human and AI players on a chosen board.
     * Humans take their turns first, followed by the AI players.
     *
     * @param humanPlayers number of human players (at least 1)
     * @param aiPlayers    number of AI players (0 or more)
     * @param layout       premium square layout
     *                     null for the standard board
     */
    public GameModel(int humanPlayers, int aiPlayers, BoardLayout layout) {
        this(humanPlayers, aiPlayers, new WordList(), new Scorer(), new Board(layout));
    }

    /** Shares one dictionary and scorer between the game and the AI strategy. */
    private GameModel(int humanPlayers, int aiPlayers, WordList wordList, Scorer scorer, Board board) {
        this(humanPlayers, aiPlayers, new GreedyStrategy(wordList, scorer),
                board, new TileBag(), wordList, scorer);
    }

    /**
     * Dependency-injection constructor to permit deterministic unit tests.
     * The supplied board should initially be empty.
     * Every player is human
     *
     * @param numPlayers number of players (2 through 4)
     * @param board      game board
     * @param tileBag    tile bag
     * @param wordList   loaded dictionary
     * @param scorer     move scorer
     */
    public GameModel(int numPlayers, Board board, TileBag tileBag,
                     WordList wordList, Scorer scorer) {
        this(numPlayers, 0, new PassStrategy(), board, tileBag, wordList, scorer);
    }
    /**
     * Dependency-injection constructor for games with AI players, so tests can
     * control the tiles, dictionary and AI strategy. Humans take their turns
     * first, followed by the AI players.
     *
     * @param humanPlayers number of human players (at least 1)
     * @param aiPlayers    number of AI players (0 or more)
     * @param aiStrategy   strategy every AI player uses to pick moves
     * @param board        game board
     * @param tileBag      tile bag
     * @param wordList     loaded dictionary
     * @param scorer       move scorer
     * @throws IllegalArgumentException if there is no human player or the
     *         total is not between 2 and 4
     */
    public GameModel(int humanPlayers, int aiPlayers, AIStrategy aiStrategy, Board board,
                     TileBag tileBag, WordList wordList, Scorer scorer) {
        int total = humanPlayers + aiPlayers;
        if (humanPlayers < 1 || total < MIN_PLAYERS || total > MAX_PLAYERS) {
            throw new IllegalArgumentException(
                    "Scrabble requires 2 to 4 players, including at least one human.");
        }
        this.board = Objects.requireNonNull(board, "board");
        this.tileBag = Objects.requireNonNull(tileBag, "tileBag");
        this.wordList = Objects.requireNonNull(wordList, "wordList");
        this.scorer = Objects.requireNonNull(scorer, "scorer");
        this.players = new ArrayList<>();

        for (int i = 0; i < humanPlayers; i++) {
            Player player = new Player("Player " + (i + 1));
            player.refillRack(tileBag);
            players.add(player);
        }

        for (int i = 0; i < aiPlayers; i++) {
            AIPlayer ai = new AIPlayer("AI " + (i + 1), aiStrategy);
            ai.refillRack(tileBag);
            players.add(ai);
        }
    }

    /** @return the model's board */
    public Board getBoard() {
        return board;
    }

    /** @return an unmodifiable list of players, in turn order */
    public List<Player> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    /** @return player whose turn it is */
    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

    /** @return zero-based index of the current player */
    public int getCurrentPlayerIndex() {
        return currentPlayerIndex;
    }

    /** @return true once the game has ended */
    public boolean isGameOver() {
        return gameOver;
    }

    /**
     * Returns the player or players with the highest score. There is more than
     * one player in the list if the top score is tied.
     *
     * @return the players with the highest score
     */
    public List<Player> getWinners() {
        List<Player> winners = new ArrayList<>();
        int best = Integer.MIN_VALUE;
        for (Player player : players) {
            if (player.getScore() > best) {
                best = player.getScore();
                winners.clear();
                winners.add(player);
            } else if (player.getScore() == best) {
                winners.add(player);
            }
        }
        return winners;
    }

    /**
     * Subscribes a view so it is notified of every change to the game.
     *
     * @param v the view to add
     */
    public void addScrabbleView(ScrabbleView v) {
        views.add(v);
    }

    /**
     * Unsubscribes a view so it no longer receives updates.
     *
     * @param v the view to remove
     */
    public void removeScrabbleView(ScrabbleView v) {
        views.remove(v);
    }

    /**
     * Sends a ScrabbleEvent to every subscribed view. The event's message is
     * the last error, or an empty string if the last action succeeded, and it
     * carries the current state of the game for the views to show.
     */
    private void notifyViews() {
        notifyViews(false);
    }

    /** Sends a state update and identifies history navigation for the GUI. */
    private void notifyViews(boolean historyNavigation) {
        ScrabbleEvent e = new ScrabbleEvent(this, lastError, board, players,
                getCurrentPlayer(), gameOver, getWinners(), canUndo(), canRedo(), historyNavigation);
        for (ScrabbleView v : views) {
            v.handleScrabbleUpdate(e);
        }
    }

    /**
     * Sends the current state of the game to every view without making a move,
     * so a new window can draw the game for the first time.
     */
    public void refreshViews() {
        lastError = "";
        notifyViews();
    }

    /** @return the explanation for the last rejected move, or an empty string */
    public String getLastError() {
        return lastError;
    }

    /**
     * Tries to play a word using standard coordinate order: 8H is horizontal,
     * beginning in row 8, column H; H8 is vertical, beginning at H8.
     *
     * @param notation position such as "8H" or "H8"
     * @param word     the full visible word, including existing overlapping letters
     * @return true if accepted; false with an explanation from getLastError()
     */
    public boolean playWord(String notation, String word) {
        if (notation == null) {
            return reject("Enter a coordinate, for example 8H or H8.");
        }
        String location = notation.trim().toUpperCase(Locale.ROOT);
        if (location.matches("\\d{1,2}[A-O]")) {
            int row = Integer.parseInt(location.substring(0, location.length() - 1)) - 1;
            int col = location.charAt(location.length() - 1) - 'A';
            return playWord(word, row, col, true);
        }
        if (location.matches("[A-O]\\d{1,2}")) {
            int col = location.charAt(0) - 'A';
            int row = Integer.parseInt(location.substring(1)) - 1;
            return playWord(word, row, col, false);
        }
        return reject("Use coordinates such as 8H (across) or H8 (down), rows 1-15 and columns A-O.");
    }

    /**
     * Validates, scores, and commits a placement. Invalid moves do not remove
     * tiles, modify scores, or advance the turn.
     *
     * @param word   full main word, including matching letters on the board. A lowercase letter means a blank tile is played as that letter
     * @param row    zero-based starting row
     * @param col    zero-based starting column
     * @param across true for left-to-right, false for top-to-bottom
     * @return whether the move was accepted
     */
    public boolean playWord(String word, int row, int col, boolean across) {
        lastError = "";
        if (gameOver) {
            return reject(GAME_OVER);
        }
        if (word == null || !word.trim().matches("[A-Za-z]{2,15}")) {
            return reject("A word must have 2 to 15 letters.");
        }
        String typed = word.trim();
        String upper = typed.toUpperCase(Locale.ROOT);

        if (row < 0 || col < 0 || row >= Board.SIZE || col >= Board.SIZE
                || (across && col + upper.length() > Board.SIZE)
                || (!across && row + upper.length() > Board.SIZE)) {
            return reject("The word does not fit on the board.");
        }

        char[][] before = snapshot();
        char[][] after = copyOf(before);
        boolean opening = isEmpty(before);
        boolean coversCentre = false;
        boolean connected = false;
        StringBuilder neededLetters = new StringBuilder();
        List<int[]> newPositions = new ArrayList<>();
        List<Tile> proposedTiles = new ArrayList<>();
        List<Tile> unusedRack = new ArrayList<>(getCurrentPlayer().getRack());

        for (int i = 0; i < upper.length(); i++) {
            int r = row + (across ? 0 : i);
            int c = col + (across ? i : 0);
            char letter = upper.charAt(i);
            boolean useBlank = Character.isLowerCase(typed.charAt(i));
            coversCentre |= r == Board.SIZE / 2 && c == Board.SIZE / 2;
            Tile existing = board.getTile(r, c);
            if (existing != null) {
                if (Character.toUpperCase(existing.getLetter()) != letter) {
                    return reject("The move conflicts with an existing tile.");
                }
                proposedTiles.add(existing); // Reuse rather than replacing this tile.
                connected = true;
            } else {
                Tile chosen;
                if (useBlank) {
                    chosen = takeBlankTile(unusedRack, letter);
                    if (chosen == null) {
                        return reject("You do not have a blank tile to use.");
                    }
                    neededLetters.append(Tile.BLANK); //The '?' tile leaves the rack
                    after[r][c] = Character.toLowerCase(letter);
                } else {
                    chosen = takeMatchingTile(unusedRack, letter);
                    if (chosen == null) {
                        return reject("Your rack does not contain the required letters.");
                    }
                    neededLetters.append(letter);
                    after[r][c] = letter;
                }
                proposedTiles.add(chosen);
                newPositions.add(new int[] { r, c });
                if (neighboursOldTile(before, r, c)) {
                    connected = true;
                }
            }
        }

        if (newPositions.isEmpty()) {
            return reject("Place at least one new tile.");
        }
        if (opening && !coversCentre) {
            return reject("The first word must cover the centre square H8.");
        }
        if (!opening && !connected) {
            return reject("Your word must connect to tiles already on the board.");
        }

        Set<String> formedWords = findFormedWords(after, newPositions);
        if (formedWords.isEmpty()) {
            return reject("The move must form a word of at least two letters.");
        }
        for (String formed : formedWords) {
            if (!wordList.isValidWord(formed)) {
                return reject("Not in the dictionary: " + formed);
            }
        }

        final int points;
        try {
            points = scorer.calculateMoveScore(before, after, board);
        } catch (IllegalArgumentException error) {
            return reject(error.getMessage());
        }

        // Board.placeWord must accept one Tile per position of the FULL word,
        // including identical existing tiles. The board implementation must
        // leave those existing tiles unchanged.
        GameState previous = captureState();
        board.placeWord(proposedTiles, row, col, across);
        if (!same(snapshot(), after)) {
            restoreState(previous);
            return reject("Board.placeWord did not apply the validated move. Board implementation is incomplete.");
        }
        List<Tile> spentTiles = getCurrentPlayer().removeLetters(neededLetters.toString());
        if (spentTiles == null || spentTiles.size() != neededLetters.length()) {
            restoreState(previous);
            throw new IllegalStateException("Player.removeLetters is not yet implemented correctly.");
        }
        getCurrentPlayer().addScore(points);
        getCurrentPlayer().refillRack(tileBag);
        scorelessTurns = 0;
        if (getCurrentPlayer().getRack().isEmpty()) {
            endGame(getCurrentPlayer());
        } else {
            advanceTurn();
        }
        recordAction(previous);
        notifyViews();
        return true;
    }

    /**
     * Exchanges one or more owned tiles. At least seven tiles must remain in
     * the bag before an exchange, as required by standard Scrabble rules.
     *
     * @param letters letters to exchange, using '?' for a blank tile
     * @return true if the tiles were exchanged and the turn advanced
     */
    public boolean exchangeTiles(String letters) {
        lastError = "";
        if (gameOver) {
            return reject(GAME_OVER);
        }
        if (letters == null || !letters.trim().matches("[A-Za-z?]{1,7}")) {
            return reject("Enter 1 to 7 letters to exchange (? for a blank).");
        }
        String upper = letters.trim().toUpperCase(Locale.ROOT);
        if (!getCurrentPlayer().hasLetters(upper)) {
            return reject("Those letters are not all in your rack.");
        }
        if (tileBag.size() < RACK_SIZE) {
            return reject("At least seven tiles must remain in the bag to exchange.");
        }
        GameState previous = captureState();
        List<Tile> returned = getCurrentPlayer().removeLetters(upper);
        if (returned == null || returned.size() != upper.length()) {
            restoreState(previous);
            throw new IllegalStateException("Player.removeLetters is not yet implemented correctly.");
        }
        getCurrentPlayer().refillRack(tileBag); // Draw BEFORE returning old tiles.
        tileBag.returnTiles(returned);
        endScorelessTurn();
        recordAction(previous);
        notifyViews();
        return true;
    }

    /** Passes without placing or exchanging tiles.
     * @return true if the turn was passed, false if the game is already over
     * */
    public boolean passTurn() {
        lastError = "";
        if (gameOver) {
            return reject(GAME_OVER);
        }
        GameState previous = captureState();
        endScorelessTurn();
        recordAction(previous);
        notifyViews();
        return true;
    }

    /**
     * Ends a turn where no points were scored (a pass or an exchange). If every
     * player has had two scoreless turns in a row, the game ends. Otherwise the
     * next player goes.
     */
    private void endScorelessTurn() {
        scorelessTurns++;
        if (scorelessTurns >= SCORELESS_ROUNDS_TO_END * players.size()) {
            endGame(null);
        } else {
            advanceTurn();
        }
    }

    /**
     * Ends the game and does the final scoring. Every player loses the points of
     * the tiles left on their rack. If a player used all their tiles, they gain
     * the total of everyone else's leftover tiles.
     *
     * @param wentOut the player who used all their tiles, or null if the game
     *                ended because of scoreless turns
     */
    private void endGame(Player wentOut) {
        int leftover = 0;
        for (Player player : players) {
            int rackValue = 0;
            for (Tile tile : player.getRack()) {
                rackValue += tile.getPoints();
            }
            player.addScore(-rackValue);
            leftover += rackValue;
        }
        if (wentOut != null) {
            wentOut.addScore(leftover);
        }
        gameOver = true;
    }

    /**
     * Moves the turn to the next player, going back to the first player after the last.
     */
    private void advanceTurn() {
        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
    }

    /** @return true if the player whose turn it is, is AI */
    public boolean isCurrentPlayerAI() {
        return getCurrentPlayer().isAI();
    }

    /**
     * Runs the current AI player's whole turn: picks a move and applies it.
     * Does nothing on a human's turn.
     *
     * @return true if an AI turn was taken, false if it's a human's turn
     */
    public boolean playAITurn() {
        if (!isCurrentPlayerAI()) {
            return false;
        }
        AIPlayer ai = (AIPlayer) getCurrentPlayer();
        applyAIMove(ai.chooseMove(board));
        return true;
    }

    /**
     * Applies a move chosen by the current AI player. If the move is null or
     * illegal, the AI swaps its whole rack instead, or passes if the bag has
     * fewer than seven tiles.
     *
     * @param move the move to play, or null if the AI found none
     */
    public void applyAIMove(Move move) {
        if (!isCurrentPlayerAI()) {
            return;
        }
        if (move != null && playWord(move.getWord(), move.getRow(), move.getCol(), move.isAcross())) {
            return; // the move was legal and has been played
        }
        boolean swapped = tileBag.size() >= RACK_SIZE
                && exchangeTiles(rackAsString(getCurrentPlayer()));
        if (!swapped) {
            passTurn(); // bag too low, or the swap was rejected (e.g. a blank tile)
        }
    }

    /**
     * Builds a string of all the letters in a player's rack, e.g. "AEIRSTN".
     *
     * @param player the player whose rack to read
     * @return the rack's letters as one string
     */
    private String rackAsString(Player player) {
        StringBuilder letters = new StringBuilder();
        for (Tile tile : player.getRack()) {
            letters.append(tile.getLetter());
        }
        return letters.toString();
    }

    /**
     * Records why a move was rejected and tells the views, so the GUI can
     * show the message.
     *
     * @param message explanation shown to the player
     * @return always false, so callers can write {@code return reject(...)}
     */
    private boolean reject(String message) {
        lastError = message;
        notifyViews();
        return false;
    }

    /**
     * Makes a copy of the board as letters for checking and scoring a move.
     * Empty squares are '\0' and blank tiles are lowercase.
     *
     * @return the board letters
     */
    private char[][] snapshot() {
        char[][] state = new char[Board.SIZE][Board.SIZE];
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Tile tile = board.getTile(row, col);
                if (tile != null) {
                    char letter = Character.toUpperCase(tile.getLetter());
                    //Blank tiles are stored lowercase so the Scorer gives them 0 points
                    state[row][col] = tile.isBlank() ? Character.toLowerCase(letter) : letter;
                }
            }
        }
        return state;
    }

    /**
     * Takes a blank tile from the unused tiles and gives it a letter.
     *
     * @param unused the rack tiles not used yet in this move
     * @param letter the letter the blank will stand for
     * @return the blank showing the letter, or null if there is no blank left
     */
    private static Tile takeBlankTile(List<Tile> unused, char letter) {
        for (int i = 0; i < unused.size(); i++) {
            if (unused.get(i).isBlank()) {
                return unused.remove(i).assignLetter(letter);
            }
        }
        return null;
    }

    /**
     * Makes a separate copy of a board, so changing the copy doesn't change the original.
     *
     * @param board the board to copy
     * @return the copy
     */
    private static char[][] copyOf(char[][] board) {
        char[][] copy = new char[board.length][];
        for (int i = 0; i < board.length; i++) {
            copy[i] = board[i].clone();
        }
        return copy;
    }
    /**
     * Checks if two boards have the same letters on every square.
     *
     * @param a the first board
     * @param b the second board
     * @return true if the boards match
     */
    private static boolean same(char[][] a, char[][] b) {
        for (int r = 0; r < a.length; r++) {
            for (int c = 0; c < a[r].length; c++) {
                if (a[r][c] != b[r][c]) {
                    return false;
                }
            }
        }
        return true;
    }
    /**
     * Checks if a board has no tiles on it.
     *
     * @param board the board letters
     * @return true if every square is empty
     */
    private static boolean isEmpty(char[][] board) {
        for (char[] row : board) {
            for (char letter : row) {
                if (letter != '\0') {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Checks if a square is next to a tile that was already on the board.
     *
     * @param before the board before this move
     * @param row    the row of the square
     * @param col    the column of the square
     * @return true if a tile is directly above, below, left or right of the square
     */
    private static boolean neighboursOldTile(char[][] before, int row, int col) {
        return (row > 0 && before[row - 1][col] != '\0')
                || (row + 1 < Board.SIZE && before[row + 1][col] != '\0')
                || (col > 0 && before[row][col - 1] != '\0')
                || (col + 1 < Board.SIZE && before[row][col + 1] != '\0');
    }

    /**
     * Takes a normal tile with the given letter from the unused tiles.
     *
     * @param unused the rack tiles not used yet in this move
     * @param letter the letter needed
     * @return the tile, or null if there is no tile with that letter
     */
    private static Tile takeMatchingTile(List<Tile> unused, char letter) {
        for (int i = 0; i < unused.size(); i++) {
            if (Character.toUpperCase(unused.get(i).getLetter()) == letter) {
                return unused.remove(i);
            }
        }
        return null;
    }

    /** Finds all horizontal and vertical words containing at least one new tile. */
    private static Set<String> findFormedWords(char[][] board, List<int[]> positions) {
        Set<String> words = new LinkedHashSet<>();
        for (int[] position : positions) {
            String horizontal = readWord(board, position[0], position[1], true);
            String vertical = readWord(board, position[0], position[1], false);
            if (horizontal.length() >= 2) {
                words.add(horizontal);
            }
            if (vertical.length() >= 2) {
                words.add(vertical);
            }
        }
        return words;
    }

    /**
     * Reads the whole word that passes through a square, in one direction.
     *
     * @param board  the board letters
     * @param row    a row the word passes through
     * @param col    a column the word passes through
     * @param across true to read across, false to read down
     * @return the word in uppercase
     */
    private static String readWord(char[][] board, int row, int col, boolean across) {
        int dr = across ? 0 : 1;
        int dc = across ? 1 : 0;
        int r = row;
        int c = col;
        while (r - dr >= 0 && c - dc >= 0 && board[r - dr][c - dc] != '\0') {
            r -= dr;
            c -= dc;
        }
        StringBuilder word = new StringBuilder();
        while (r < Board.SIZE && c < Board.SIZE && board[r][c] != '\0') {
            word.append(board[r][c]);
            r += dr;
            c += dc;
        }
        return word.toString().toUpperCase(Locale.ROOT);
    }

    /** @return whether an earlier successful action can be undone */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /** @return whether an undone action can be restored */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /** @return an independent memento of the current game */
    private GameState captureState() {
        return new GameState(board, players, tileBag, currentPlayerIndex,
                scorelessTurns, gameOver);
    }

    /** Restores a memento without creating history or notifying views. */
    private void restoreState(GameState state) {
        state.restore(board, players, tileBag);
        currentPlayerIndex = state.getCurrentPlayerIndex();
        scorelessTurns = state.getScorelessTurns();
        gameOver = state.isGameOver();
    }

    /** Records the pre-action state only after a successful new action. */
    private void recordAction(GameState previous) {
        undoStack.push(previous);
        redoStack.clear();
    }

    /**
     * Restores the previous turn, including final scores if the game had ended.
     * @return true if a state was restored; false if there is no history
     */
    public boolean undo() {
        if (!canUndo()) return false;
        GameState current = captureState();
        GameState previous = undoStack.pop();
        restoreState(previous);
        redoStack.push(current);
        lastError = "";
        notifyViews(true);
        return true;
    }

    /**
     * Restores the state that was undone, without playing or drawing again.
     * @return true if a state was restored; false if redo history is empty
     */
    public boolean redo() {
        if (!canRedo()) return false;
        GameState current = captureState();
        GameState next = redoStack.pop();
        restoreState(next);
        undoStack.push(current);
        lastError = "";
        notifyViews(true);
        return true;
    }

    /**
     * Saves the whole game to a file using Java serialization. The views are
     * not saved. The game is written to a temporary file first and then
     * moved into place, so a failed save never damages an older save.
     *
     * @param file where to save the game
     * @throws IOException if the file cannot be written
     */
    public void saveGame(File file) throws IOException {
        Objects.requireNonNull(file, "file");
        Path target = file.toPath().toAbsolutePath();
        Path temp = Files.createTempFile(target.getParent(), "scrabble", ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeObject(this);
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp); // only still there if something failed
        }
    }


    /**
     * Loads a game saved by saveGame. A new GameModel is returned and nothing
     * else is changed, so if loading fails the current game is untouched.
     * The loaded game has no views; the caller adds its window and calls
     * refreshViews().
     *
     * @param file the save file to read
     * @return the loaded game
     * @throws IOException with a message for the player if the file is
     *         missing, not a save, damaged, or from another version
     */
    public static GameModel loadGame(File file) throws IOException {
        Objects.requireNonNull(file, "file");
        String name = file.getName();
        if (!file.isFile()) {
            throw new FileNotFoundException("Could not find the file " + name + ".");
        }
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(file.toPath())))) {
            Object saved = in.readObject();
            if (!(saved instanceof GameModel)) {
                throw new IOException(name + " is not a Scrabble save file.");
            }
            return (GameModel) saved;
        } catch (StreamCorruptedException | ClassNotFoundException e) {
            throw new IOException(name + " is not a Scrabble save file.", e);
        } catch (InvalidClassException e) {
            throw new IOException(name + " was saved by a different version of the game.", e);
        } catch (EOFException | InvalidObjectException | RuntimeException e) {
            throw new IOException(name + " is damaged or incomplete.", e);
        }
    }

    /**
     * Called by Java while a saved game is read back in. Reads the saved
     * fields, checks they make sense, and makes a new empty list of views,
     * since views are transient and so are not in the file.
     *
     * @param in the stream the game is read from
     * @throws IOException if the stream cannot be read
     * @throws ClassNotFoundException if a saved class is missing
     */
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (board == null || tileBag == null || wordList == null || scorer == null
                || players == null || players.size() < MIN_PLAYERS || players.size() > MAX_PLAYERS
                || currentPlayerIndex < 0 || currentPlayerIndex >= players.size()) {
            throw new InvalidObjectException("The saved game is not a valid Scrabble game.");
        }
        views = new ArrayList<>();
    }

}