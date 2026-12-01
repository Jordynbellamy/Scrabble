import javax.swing.*;
import java.awt.*;
/**
 * The window for the Scrabble game. It shows the board, the scores, the current
 * player's tiles, and the controls for each move
 *
 * @author Jordyn Bellamy
 * @author Kosi Chukwuezi
 */
public class ScrabbleFrame extends JFrame implements ScrabbleView {
    private GameModel model;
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
    /**
     * Builds the window and connects it to the model and controller
     *
     * @param model the game to show
     */
    public ScrabbleFrame(GameModel model) {
        super("Scrabble");
        this.model = model;
        ScrabbleController controller = new ScrabbleController(model, this);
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

        JButton playButton = new JButton("Play Word");
        JButton exchangeButton = new JButton("Exchange");
        JButton passButton = new JButton("Pass");
        playButton.setActionCommand("PLAY");
        exchangeButton.setActionCommand("EXCHANGE");
        passButton.setActionCommand("PASS");
        playButton.addActionListener(controller);
        exchangeButton.addActionListener(controller);
        passButton.addActionListener(controller);

        JPanel controls = new JPanel();
        controls.add(new JLabel("Letters:"));
        controls.add(wordField);
        controls.add(acrossButton);
        controls.add(downButton);
        controls.add(playButton);
        controls.add(exchangeButton);
        controls.add(passButton);

        //Bottom of the window: the tiles, then the controls, then messages
        JPanel bottom = new JPanel(new GridLayout(3, 1));
        bottom.add(rackLabel);
        bottom.add(controls);
        bottom.add(statusLabel);

        add(scoresLabel, BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        model.addScrabbleView(this);
        redraw();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        pack();
        setVisible(true);
        startAITurnIfNeeded();
    }
    /** Shows the board, scores, and current player's tiles from the model */
    public void redraw() {
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Tile tile = model.getBoard().getTile(row, col);
                if (tile != null && tile.isBlank()) {
                    squares[row][col].setText("" + Character.toLowerCase(tile.getLetter()));
                    squares[row][col].setToolTipText("Blank tile, worth 0 points");
                    squares[row][col].setBackground(Color.LIGHT_GRAY);
                } else if (tile != null) {
                    squares[row][col].setText("" + tile.getLetter());
                    squares[row][col].setToolTipText(null);
                    squares[row][col].setBackground(Color.LIGHT_GRAY);
                } else {
                    PremiumSquare premium = model.getBoard().getPremium(row, col);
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
        for (Player player : model.getPlayers()) {
            scores += player.getName() + ": " + player.getScore() + "     ";
        }
        scoresLabel.setText(scores);


        Player current = model.getCurrentPlayer();

        if (current.isAI()) {
            rackLabel.setText(current.getName() + " is taking its turn"); //Don't show the AI's tiles
        } else {
            rackLabel.setText(current.getName() + "'s tiles: " + current.getRack());
            statusLabel.setText("Click a square to start your word on, or exchange or pass. Type ? for a blank");
        }
        wordField.setText("");

        if (model.isGameOver()) {
            showGameOver();
        }
    }

    /** Shows the final scores and the winner once the game has ended */
    private void showGameOver() {
        rackLabel.setText("");
        String winners = "";
        for (Player winner : model.getWinners()) {
            if (!winners.isEmpty()) {
                winners += " and ";
            }
            winners += winner.getName();
        }
        statusLabel.setText("Game over! Winner: " + winners);

        if (!gameOverShown) { //Only show the popup once
            gameOverShown = true;
            String finalScores = "";
            for (Player player : model.getPlayers()) {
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
        redraw(); //Clears the last highlighted square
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
     * Shows a message at the bottom of the window
     *
     * @param message the message to show
     */
    public void setStatus(String message) {
        statusLabel.setText(message);
    }


    /**
     * Called by the model after every move. An empty message means the move worked,
     * so the window is redrawn. Otherwise the message says why the move was rejected
     *
     * @param e the event from the model
     */
    @Override
    public void handleScrabbleUpdate(ScrabbleEvent e) {
        if (e.getMessage().isEmpty()) {
            redraw();
            startAITurnIfNeeded();
        } else if (!model.isCurrentPlayerAI()) {
            statusLabel.setText("Move rejected: " + e.getMessage());
        }
    }

    /**
     * If it's an AI player's turn, picks its move on a background thread so the
     * window doesn't freeze, then applies the move back on the Swing thread.
     */
    private void startAITurnIfNeeded() {
        if (aiTurnRunning || model.isGameOver() || !model.isCurrentPlayerAI()) {
            return;
        }
        aiTurnRunning = true;
        AIPlayer ai = (AIPlayer) model.getCurrentPlayer();
        statusLabel.setText(ai.getName() + " is thinking...");

        new SwingWorker<Move, Void>() {
            @Override
            protected Move doInBackground() throws Exception {
                Thread.sleep(AI_DELAY_MS);
                return ai.chooseMove(model.getBoard()); //Only reads the board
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
                model.applyAIMove(move);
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
            new ScrabbleFrame(new GameModel(setup.getHumanCount(), setup.getAiCount()));
        }
    }
}