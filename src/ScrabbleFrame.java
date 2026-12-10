import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.File;
/**
 * The window for the Scrabble game. It shows the board, the scores, the current
 * player's tiles, and the controls for each move
 *
 * @author Jordyn Bellamy
 * @author Kosi Chukwuezi
 */
public class ScrabbleFrame extends JFrame implements ScrabbleView {
    private final ScrabbleController controller;
    private ScrabbleEvent lastEvent;
    private final JButton[][] squares = new JButton[Board.SIZE][Board.SIZE];
    private final JLabel scoresLabel = new JLabel();
    private final JLabel rackLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JTextField wordField = new JTextField(10);
    private final JRadioButton acrossButton = new JRadioButton("Across", true);
    private final JRadioButton downButton = new JRadioButton("Down");
    /** Pause before an AI move is applied, so players can see what happened. */
    private static final int AI_DELAY_MS = 600;

    private boolean gameOverShown = false;


    /** True while an AI is picking its move, so only one AI turn runs at a time. */
    private boolean aiTurnRunning = false;

    /** File ending used for saved games. */
    private static final String SAVE_EXTENSION = "scrabble";

    /** One chooser, so it remembers the last folder used. */
    private final JFileChooser fileChooser = new JFileChooser();

    private boolean historyPaused = false;
    private final JButton playButton = new JButton("Play Word");
    private final JButton exchangeButton = new JButton("Exchange");
    private final JButton passButton = new JButton("Pass");
    private final JButton undoButton = new JButton("Undo");
    private final JButton redoButton = new JButton("Redo");
    private final JButton resumeAIButton = new JButton("Resume AI");
    /**
     * Builds the window and connects it to the model and controller
     *
     * @param model the game to show
     */
    public ScrabbleFrame(GameModel model) {
        super("Scrabble - " + model.getBoard().getLayoutName() + " board");
        controller = new ScrabbleController(model, this);
        //Board: a 16x16 grid so there is room for the column letters and row numbers
        JPanel boardPanel = new JPanel(new GridLayout(Board.SIZE + 1, Board.SIZE + 1));
        boardPanel.add(new JLabel(""));

        for (int col = 0; col < Board.SIZE; col++) {
            boardPanel.add(new JLabel("" + (char) ('A' + col), SwingConstants.CENTER));
        }

        for (int row = 0; row < Board.SIZE; row++) {
            boardPanel.add(new JLabel("" + (row + 1), SwingConstants.CENTER));

            for (int col = 0; col < Board.SIZE; col++) {
                JButton square = new JButton();
                square.setPreferredSize(new Dimension(40, 40));
                square.setMargin(new Insets(0, 0, 0, 0));
                square.setActionCommand("SQUARE " + row + " " + col); //Tells the controller which square was clicked
                square.addActionListener(controller);
                squares[row][col] = square;
                boardPanel.add(square);
            }
        }
        //Across and Down are in a group so only one can be picked
        ButtonGroup direction = new ButtonGroup();
        direction.add(acrossButton);
        direction.add(downButton);

        playButton.setActionCommand("PLAY");
        exchangeButton.setActionCommand("EXCHANGE");
        passButton.setActionCommand("PASS");
        playButton.addActionListener(controller);
        exchangeButton.addActionListener(controller);
        passButton.addActionListener(controller);
        undoButton.setActionCommand("UNDO");
        redoButton.setActionCommand("REDO");
        resumeAIButton.setActionCommand("RESUME_AI");
        undoButton.addActionListener(controller);
        redoButton.addActionListener(controller);
        resumeAIButton.addActionListener(controller);

        JPanel controls = new JPanel();
        controls.add(new JLabel("Letters:"));
        controls.add(wordField);
        controls.add(acrossButton);
        controls.add(downButton);
        controls.add(playButton);
        controls.add(exchangeButton);
        controls.add(passButton);
        controls.add(undoButton);
        controls.add(redoButton);
        controls.add(resumeAIButton);

        //Bottom of the window: the tiles, then the controls, then messages
        JPanel bottom = new JPanel(new GridLayout(3, 1));
        bottom.add(rackLabel);
        bottom.add(controls);
        bottom.add(statusLabel);

        //Game menu: Save and Load
        JMenuItem saveItem = new JMenuItem("Save Game...");
        JMenuItem loadItem = new JMenuItem("Load Game...");
        saveItem.setActionCommand("SAVE");
        loadItem.setActionCommand("LOAD");
        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx(); //Ctrl, or Cmd on a Mac
        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcut));
        loadItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, shortcut));
        saveItem.addActionListener(controller);
        loadItem.addActionListener(controller);
        JMenu gameMenu = new JMenu("Game");
        gameMenu.add(saveItem);
        gameMenu.add(loadItem);
        JMenuBar menuBar = new JMenuBar();
        menuBar.add(gameMenu);
        setJMenuBar(menuBar);

        fileChooser.setFileFilter(new FileNameExtensionFilter(
                "Scrabble saves (*." + SAVE_EXTENSION + ")", SAVE_EXTENSION));


        add(scoresLabel, BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        model.addScrabbleView(this);
        model.refreshViews();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        pack();
        setVisible(true);
    }

    /**
     * Shows the board, scores, and current player's tiles from an event
     *
     * @param e the event with the current state of the game
     */
    private void redraw(ScrabbleEvent e) {
        lastEvent = e;
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Tile tile = e.getBoard().getTile(row, col);
                if (tile != null && tile.isBlank()) {
                    squares[row][col].setText("" + Character.toLowerCase(tile.getLetter()));
                    squares[row][col].setToolTipText("Blank tile, worth 0 points");
                    squares[row][col].setBackground(Color.LIGHT_GRAY);
                } else if (tile != null) {
                    squares[row][col].setText("" + tile.getLetter());
                    squares[row][col].setToolTipText(null);
                    squares[row][col].setBackground(Color.LIGHT_GRAY);
                } else {
                    PremiumSquare premium = e.getBoard().getPremium(row, col);
                    squares[row][col].setText(premium.getLabel());
                    squares[row][col].setToolTipText(premium == PremiumSquare.NORMAL
                            ? "Ordinary square" : premium.name() + " (new tiles only)");
                    squares[row][col].setOpaque(true);
                    switch (premium) {
                        case DL: squares[row][col].setBackground(new Color(173, 216, 230)); break;
                        case TL: squares[row][col].setBackground(new Color(100, 149, 237)); break;
                        case DW: squares[row][col].setBackground(new Color(255, 182, 193)); break;
                        case TW: squares[row][col].setBackground(new Color(240, 128, 128)); break;
                        default: squares[row][col].setBackground(null);
                    }
                }
            }
        }

        String scores = "";
        for (Player player : e.getPlayers()) {
            scores += player.getName() + ": " + player.getScore() + "     ";
        }
        scoresLabel.setText(scores);


        Player current = e.getCurrentPlayer();

        if (current.isAI()) {
            rackLabel.setText(current.getName() + " is taking its turn"); //Don't show the AI's tiles
        } else {
            rackLabel.setText(formatRack(current));
            statusLabel.setText("Click a square to start your word on, or exchange or pass. Type ? for a blank");
        }
        wordField.setText("");

        updateHistoryControls();
        if (e.isGameOver()) {
            showGameOver(e);
        } else {
            gameOverShown = false;
        }
    }

    /**
     * Shows the final scores and the winner once the game has ended
     *
     * @param e the event with the final state of the game
     */
    private void showGameOver(ScrabbleEvent e) {
        rackLabel.setText("");
        String winners = "";
        for (Player winner : e.getWinners()) {
            if (!winners.isEmpty()) {
                winners += " and ";
            }
            winners += winner.getName();
        }
        statusLabel.setText("Game over! Winner: " + winners);

        if (!gameOverShown) { //Only show the popup once
            gameOverShown = true;
            String finalScores = "";
            for (Player player : e.getPlayers()) {
                finalScores += player.getName() + ": " + player.getScore() + "\n";
            }
            JOptionPane.showMessageDialog(this, "Final scores:\n" + finalScores + "\nWinner: " + winners,
                    "Game over", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * Asks the player which letter a blank tile should be
     *
     * @param blankNumber which blank in the word this is (1 for the first blank, 2 for the second)
     * @return the letter picked, or null if the player closed the picker
     */
    public Character askBlankLetter(int blankNumber) {
        Character[] letters = new Character[26];
        for (int i = 0; i < 26; i++) {
            letters[i] = (char) ('A' + i);
        }
        return (Character) JOptionPane.showInputDialog(this, "Which letter should blank #" + blankNumber + " be?",
                "Blank tile", JOptionPane.QUESTION_MESSAGE, null, letters, letters[0]);
    }

    /**
     * Highlights the square a word will start on
     *
     * @param row the row of the square
     * @param col the column of the square
     */
    public void selectSquare(int row, int col) {
        redraw(lastEvent); //Clears the last highlighted square
        squares[row][col].setBackground(Color.YELLOW);
        statusLabel.setText("Type your word, pick Across or Down, then click Play Word");
    }

    /** @return the letters typed in the text box */
    public String getLetters() {
        return wordField.getText();
    }

    /** @return true if Across is picked, false if Down is picked */
    public boolean isAcross() {
        return acrossButton.isSelected();
    }

    /**
     * Asks where to save. Adds .scrabble if it was left off, and asks
     * before replacing a file that already exists.
     *
     * @return the file to save to, or null if the player cancelled
     */
    public File chooseSaveFile() {
        fileChooser.setDialogTitle("Save Game");
        if (fileChooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = fileChooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith("." + SAVE_EXTENSION)) {
            file = new File(file.getParentFile(), file.getName() + "." + SAVE_EXTENSION);
        }
        if (file.exists()) {
            int answer = JOptionPane.showConfirmDialog(this, file.getName() + " already exists. Replace it?",
                    "Replace save?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return file;
    }

    /**
     * Asks which saved game to open.
     *
     * @return the file to load, or null if the player cancelled
     */
    public File chooseLoadFile() {
        fileChooser.setDialogTitle("Load Game");
        if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        return fileChooser.getSelectedFile();
    }

    /**
     * Shows an error popup, for example after a failed save or load.
     *
     * @param title   the popup's title
     * @param message what went wrong
     */
    public void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    /** @return true while an AI player is choosing its move */
    public boolean isAITurnRunning() {
        return aiTurnRunning;
    }

    /**
     * Gets the window ready for a different game, so the loaded game's
     * game-over popup can still show.
     */
    public void resetForLoadedGame() {
        gameOverShown = false;
        lastEvent = null;
    }

    /**
     * Shows a message at the bottom of the window
     *
     * @param message the message to show
     */
    public void setStatus(String message) {
        statusLabel.setText(message);
    }


    /**
     * Called by the model after every move. An empty message means the move worked,
     * so the window is redrawn, otherwise the message says why the move was rejected
     *
     * @param e the event from the model
     */
    @Override
    public void handleScrabbleUpdate(ScrabbleEvent e) {
        if (e.getMessage().isEmpty()) {
            if (e.isHistoryNavigation()) {
                historyPaused = e.getCurrentPlayer().isAI() && !e.isGameOver();
            } else if (!e.getCurrentPlayer().isAI() || e.isGameOver()) {
                historyPaused = false;
            }
            redraw(e);
            if (historyPaused) {
                statusLabel.setText("AI turn restored. Undo, Redo, or Resume AI.");
            } else {
                startAITurnIfNeeded(e);
            }
        } else if (!e.getCurrentPlayer().isAI()) {
            statusLabel.setText("Move rejected: " + e.getMessage());
        }
    }

    /**
     * If it's an AI player's turn, picks its move on a background thread so the
     * window doesn't freeze, then has the controller play it on the Swing thread.
     *
     * @param e the event with the current state of the game
     */
    private void startAITurnIfNeeded(ScrabbleEvent e) {
        if (aiTurnRunning || historyPaused || e.isGameOver() || !e.getCurrentPlayer().isAI()) {
            return;
        }
        aiTurnRunning = true;
        updateHistoryControls();
        AIPlayer ai = (AIPlayer) e.getCurrentPlayer();
        Board board = e.getBoard();
        statusLabel.setText(ai.getName() + " is thinking...");

        new SwingWorker<Move, Void>() {
            @Override
            protected Move doInBackground() throws Exception {
                Thread.sleep(AI_DELAY_MS);
                return ai.chooseMove(board); //Only reads the board
            }

            @Override
            protected void done() {
                Move move;
                try {
                    move = get();
                } catch (Exception ex) {
                    move = null; //If the strategy crashes, the AI swaps or passes instead of freezing
                }
                aiTurnRunning = false; //Cleared before applying so the next AI can start
                controller.playAIMove(move);
                updateHistoryControls();
            }
        }.execute();
    }
    /**
     * Asks how many human and AI players there are, then opens the game
     *
     * @param args not used
     */
    public static void main(String[] args) {
        PlayerSetupDialog setup = new PlayerSetupDialog(null);
        setup.setVisible(true); // waits here until the dialog closes
        if (setup.isConfirmed()) {
            new ScrabbleFrame(new GameModel(setup.getHumanCount(), setup.getAiCount(),
                    setup.getSelectedLayout()));
        }
    }

    /**
     * Shows a player's tiles as bold letters with their points written small,
     * for example A1 E1 ?0, so each tile is easy to pick out
     *
     * @param player the player whose tiles to show
     * @return the text for the rack label
     */
    private String formatRack(Player player) {
        String text = "<html>" + player.getName() + "'s tiles:&nbsp;&nbsp;";
        for (Tile tile : player.getRack()) {
            text += "<b>" + tile.getLetter() + "</b><sub>" + tile.getPoints() + "</sub>&nbsp;&nbsp;&nbsp;";
        }
        return text + "</html>";
    }

    /** @return whether ordinary human actions are allowed right now */
    public boolean isHumanInputAllowed() {
        return lastEvent != null && !aiTurnRunning && !lastEvent.isGameOver()
                && !lastEvent.getCurrentPlayer().isAI();
    }

    /** Refreshes control availability from the latest model event. */
    private void updateHistoryControls() {
        boolean human = isHumanInputAllowed();
        playButton.setEnabled(human);
        exchangeButton.setEnabled(human);
        passButton.setEnabled(human);
        wordField.setEnabled(human);
        acrossButton.setEnabled(human);
        downButton.setEnabled(human);
        for (JButton[] row : squares) {
            for (JButton square : row) square.setEnabled(human);
        }
        undoButton.setEnabled(lastEvent != null && !aiTurnRunning && lastEvent.canUndo());
        redoButton.setEnabled(lastEvent != null && !aiTurnRunning && lastEvent.canRedo());
        resumeAIButton.setEnabled(lastEvent != null && !aiTurnRunning && historyPaused
                && !lastEvent.isGameOver() && lastEvent.getCurrentPlayer().isAI());
    }

    /** Resumes an AI turn deliberately paused by history navigation. */
    public void resumeAI() {
        if (lastEvent == null || aiTurnRunning || lastEvent.isGameOver()
                || !lastEvent.getCurrentPlayer().isAI() || !historyPaused) return;
        historyPaused = false;
        startAITurnIfNeeded(lastEvent);
    }
}