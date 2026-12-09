import javax.swing.*;
import java.awt.*;

/**
 * Modal dialog shown at startup that lets the user choose how many
 * human and AI players are in the game (2 to 4 total, at least one human),
 * and which board to play on.
 *
 * @author Kosi Chukwuezi
 */
public class PlayerSetupDialog extends JDialog {

    /** Minimum number of players allowed in a game. */
    public static final int MIN_PLAYERS = 2;

    /** Maximum number of players allowed in a game. */
    public static final int MAX_PLAYERS = 4;

    private final JSpinner humanSpinner;
    private final JSpinner aiSpinner;
    private final JComboBox<BoardLayout> boardBox;
    private final JLabel errorLabel;
    private boolean confirmed = false;

    /**
     * Creates the setup dialog.
     *
     * @param owner the parent frame, or null if there is none yet
     */
    public PlayerSetupDialog(JFrame owner) {
        super(owner, "Player Setup", true); // true = modal, so main waits for it

        humanSpinner = new JSpinner(new SpinnerNumberModel(1, 1, MAX_PLAYERS, 1));
        aiSpinner = new JSpinner(new SpinnerNumberModel(1, 0, MAX_PLAYERS - 1, 1));
        errorLabel = new JLabel(" ");
        errorLabel.setForeground(Color.RED);
        boardBox = new JComboBox<>(loadBoards());

        JPanel fields = new JPanel(new GridLayout(2, 2, 8, 8));
        fields.add(new JLabel("Human players:"));
        fields.add(humanSpinner);
        fields.add(new JLabel("AI players:"));
        fields.add(aiSpinner);
        fields.add(new JLabel("Board:"));
        fields.add(boardBox);

        JButton startButton = new JButton("Start Game");
        JButton cancelButton = new JButton("Cancel");
        startButton.addActionListener(e -> onStart());
        cancelButton.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelButton);
        buttons.add(startButton);

        JPanel south = new JPanel(new BorderLayout());
        south.add(errorLabel, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(new JLabel("Choose 2 to 4 players total."), BorderLayout.NORTH);
        content.add(fields, BorderLayout.CENTER);
        content.add(south, BorderLayout.SOUTH);

        setContentPane(content);
        getRootPane().setDefaultButton(startButton); // Enter presses Start
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /**
     * Checks whether a mix of players is allowed.
     *
     * @param humans number of human players
     * @param ais    number of AI players
     * @return true if there is at least one human and 2 to 4 players total
     */
    public static boolean isValidCount(int humans, int ais) {
        int total = humans + ais;
        return humans >= 1 && ais >= 0 && total >= MIN_PLAYERS && total <= MAX_PLAYERS;
    }

    /** Closes the dialog if the counts are valid, otherwise shows an error. */
    private void onStart() {
        if (!isValidCount(getHumanCount(), getAiCount())) {
            errorLabel.setText("Total players must be between "
                    + MIN_PLAYERS + " and " + MAX_PLAYERS + ".");
            pack();
            return;
        }
        confirmed = true;
        dispose();
    }

    /** @return true if the user pressed Start with valid counts */
    public boolean isConfirmed() {
        return confirmed;
    }

    /** @return the number of human players selected */
    public int getHumanCount() {
        return (Integer) humanSpinner.getValue();
    }

    /** @return the number of AI players selected */
    public int getAiCount() {
        return (Integer) aiSpinner.getValue();
    }

    /**
     * Loads every board in {@link BoardLoader#AVAILABLE_BOARDS}. A board whose
     * file is missing or broken is left out of the list and its error is shown
     * at the bottom of the dialog, so one bad file doesn't stop the game.
     *
     * @return the boards that loaded successfully, in order
     */
    private BoardLayout[] loadBoards() {
        java.util.List<BoardLayout> boards = new java.util.ArrayList<>();
        for (String key : BoardLoader.AVAILABLE_BOARDS) {
            try {
                boards.add(BoardLoader.load(key));
            } catch (BoardFormatException e) {
                errorLabel.setText("Skipped a board: " + e.getMessage());
            }
        }
        return boards.toArray(new BoardLayout[0]);
    }

    /**
     * @return the board chosen in the list, or null if no board file could be
     *         loaded (the game then uses the built-in standard board)
     */
    public BoardLayout getSelectedLayout() {
        return (BoardLayout) boardBox.getSelectedItem();
    }
}