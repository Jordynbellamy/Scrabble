import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
/**
 * ScrabbleController clicks in the Scrabble window into moves on the model
 *
 * @author Jordyn Bellamy
 */
public class ScrabbleController implements ActionListener {
    private GameModel model; // not final: loading a saved game swaps in a new model
    private final ScrabbleFrame frame;
    private int selectedRow = -1;
    private int selectedCol = -1;

    /**
     * Creates a controller for the Scrabble game and its window
     *
     * @param model the game
     * @param frame the window
     */
    public ScrabbleController(GameModel model, ScrabbleFrame frame) {
        this.model = model;
        this.frame = frame;
    }

    /**
     * Does the move for the button that was clicked
     *
     * @param e the click
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        String[] command = e.getActionCommand().split(" "); //"SQUARE 7 7" becomes ["SQUARE", "7", "7"]

        // History operations may also restore an AI turn or an ended game.
        if (command[0].equals("UNDO") || command[0].equals("REDO")) {
            if (frame.isAITurnRunning()) {
                frame.setStatus("Wait for the AI to finish before changing history.");
                return;
            }
            boolean changed = command[0].equals("UNDO") ? model.undo() : model.redo();
            if (changed) {
                selectedRow = -1;
                selectedCol = -1;
            } else {
                frame.setStatus("Nothing to " + command[0].toLowerCase(java.util.Locale.ROOT) + ".");
            }
            return;
        }
        if (command[0].equals("RESUME_AI")) {
            frame.resumeAI();
            return;
        }
        if (command[0].equals("SAVE")) {
            saveGame();
            return;
        }
        if (command[0].equals("LOAD")) {
            loadGame();
            return;
        }
        // A human must not mutate the board while a worker is reading it.
        if (!frame.isHumanInputAllowed()) {
            return;
        }

        if (command[0].equals("SQUARE")) {
            selectedRow = Integer.parseInt(command[1]);
            selectedCol = Integer.parseInt(command[2]);
            frame.selectSquare(selectedRow, selectedCol);

        } else if (command[0].equals("PLAY")) {
            if (selectedRow == -1) {
                frame.setStatus("Click the square your word starts on first");
                return;
            }
            String word = chooseBlankLetters(frame.getLetters());
            if (word != null && model.playWord(word, selectedRow, selectedCol, frame.isAcross())) {
                selectedRow = -1; //The word was played, so the next player starts with no square selected
            }

        } else if (command[0].equals("EXCHANGE")) {
            if (model.exchangeTiles(frame.getLetters())) {
                selectedRow = -1;
            }

        } else if (command[0].equals("PASS")) {
            model.passTurn();
            selectedRow = -1;

        } else if (command[0].equals("SAVE")) {
            saveGame();

        } else if (command[0].equals("LOAD")) {
            loadGame();
        }
    }


    /** Asks where to save, then saves. Shows an error if it can't. */
    private void saveGame() {
        File file = frame.chooseSaveFile();
        if (file == null) {
            return; //The player cancelled
        }
        try {
            model.saveGame(file);
            frame.setStatus("Game saved to " + file.getName());
        } catch (IOException ex) {
            frame.showError("Save failed", "Could not save the game: " + ex.getMessage());
        }
    }

    /**
     * Asks for a save file and loads it. If loading fails, the current game
     * keeps going. If it works, the window switches to the loaded game.
     */
    private void loadGame() {
        if (frame.isAITurnRunning()) {
            frame.setStatus("Wait for the AI to finish its turn, then load");
            return;
        }
        File file = frame.chooseLoadFile();
        if (file == null) {
            return; //The player cancelled
        }
        GameModel loaded;
        try {
            loaded = GameModel.loadGame(file);
        } catch (IOException ex) {
            frame.showError("Load failed", ex.getMessage() + "\nYour current game has not been changed.");
            return;
        }
        model.removeScrabbleView(frame);
        model = loaded;
        selectedRow = -1;
        selectedCol = -1;
        frame.resetForLoadedGame();
        model.addScrabbleView(frame);
        model.refreshViews(); //Redraws the window with the loaded game
        if (!model.isGameOver() && !model.isCurrentPlayerAI()) {
            frame.setStatus("Loaded " + file.getName() + ". It's " + model.getCurrentPlayer().getName() + "'s turn");
        }
    }

    /**
     * Turns the typed word into the form the model expects. Normal letters become
     * uppercase, and each '?' is replaced by the letter the player picks for that
     * blank, in lowercase. For example C?T with A picked becomes CaT
     *
     * @param typed the word as the player typed it
     * @return the word for the model, or null if the player cancelled picking a letter
     */
    private String chooseBlankLetters(String typed) {
        StringBuilder word = new StringBuilder();
        int blankNumber = 0;
        for (char c : typed.trim().toCharArray()) {
            if (c == Tile.BLANK) {
                blankNumber++;
                Character letter = frame.askBlankLetter(blankNumber);
                if (letter == null) { //The player closed the picker
                    frame.setStatus("Move cancelled, no letter was picked for the blank");
                    return null;
                }
                word.append(Character.toLowerCase(letter));
            } else {
                word.append(Character.toUpperCase(c));
            }
        }
        return word.toString();
    }

    /**
     * Plays the move an AI player picked. The frame calls this once the AI has
     * finished choosing, so the view never changes the model itself
     *
     * @param move the AI's move, or null if it found none
     */
    public void playAIMove(Move move) {
        model.applyAIMove(move);
    }
}