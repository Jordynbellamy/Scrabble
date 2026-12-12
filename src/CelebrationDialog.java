import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Random;

/**
 * Popup shown when the game ends. It shows falling confetti, a pulsing
 * winner message, the final scores, and a Close button.
 *
 * @author Jordyn Bellamy
 */
public class CelebrationDialog extends JDialog {

    private static final int DIALOG_WIDTH = 450;
    private static final int DIALOG_HEIGHT = 350;
    private static final int CONFETTI_COUNT = 80;

    private final Timer timer;

    /**
     * Creates the celebration popup
     *
     * @param owner   the main game window
     * @param winners the players with the highest score (more than one means a tie)
     * @param players all the players, used to show the final scores
     */
    public CelebrationDialog(JFrame owner, List<Player> winners, List<Player> players) {
        super(owner, "Game over", true);

        String message = makeWinnerMessage(winners);
        CelebrationPanel panel = new CelebrationPanel(message, players);

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(closeButton);

        setLayout(new BorderLayout());
        add(panel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        //Moves the confetti and redraws the panel about 30 times a second
        timer = new Timer(33, e -> panel.step());
        timer.start();

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setSize(DIALOG_WIDTH, DIALOG_HEIGHT);
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /**
     * Builds the big message at the top, like "Alice wins!" or "It's a tie!"
     *
     * @param winners the players with the highest score
     * @return the message to show
     */
    public static String makeWinnerMessage(List<Player> winners) {
        if (winners.size() == 1) {
            return winners.get(0).getName() + " wins!";
        }
        return "It's a tie!";
    }

    /**
     * Stops the timer when the popup closes so it doesn't keep running
     */
    @Override
    public void dispose() {
        timer.stop();
        super.dispose();
    }

    /**
     * The panel that draws the confetti, the winner message and the scores
     */
    private static class CelebrationPanel extends JPanel {

        private final String message;
        private final List<Player> players;

        //One spot in each array for each piece of confetti
        private final int[] x = new int[CONFETTI_COUNT];
        private final int[] y = new int[CONFETTI_COUNT];
        private final int[] speed = new int[CONFETTI_COUNT];
        private final Color[] color = new Color[CONFETTI_COUNT];

        private final Color[] colors = {Color.RED, Color.ORANGE, Color.YELLOW,
                Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.PINK};
        private final Random random = new Random();

        private int tick = 0; //Counts timer steps, used to make the text pulse

        /**
         * Creates the panel and puts the confetti in random starting spots
         *
         * @param message the winner message
         * @param players all the players
         */
        public CelebrationPanel(String message, List<Player> players) {
            this.message = message;
            this.players = players;
            setBackground(Color.WHITE);

            for (int i = 0; i < CONFETTI_COUNT; i++) {
                x[i] = random.nextInt(DIALOG_WIDTH);
                y[i] = random.nextInt(DIALOG_HEIGHT) - DIALOG_HEIGHT; //Start above the panel
                speed[i] = 2 + random.nextInt(4);
                color[i] = colors[random.nextInt(colors.length)];
            }
        }

        /**
         * Moves every piece of confetti down and redraws the panel
         */
        public void step() {
            if (getHeight() == 0) { //Window isn't on screen yet
                return;
            }
            tick++;
            for (int i = 0; i < CONFETTI_COUNT; i++) {
                y[i] += speed[i];
                if (y[i] > getHeight()) { //Fell off the bottom, start again at the top
                    y[i] = -10;
                    x[i] = random.nextInt(getWidth());
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            //Confetti
            for (int i = 0; i < CONFETTI_COUNT; i++) {
                g.setColor(color[i]);
                g.fillRect(x[i], y[i], 6, 10);
            }

            //Winner message, gets bigger and smaller over time
            int size = 30 + (int) (4 * Math.sin(tick / 5.0));
            g.setFont(new Font("SansSerif", Font.BOLD, size));
            g.setColor(new Color(200, 140, 0));
            drawCentered(g, message, 70);

            //Final scores
            g.setFont(new Font("SansSerif", Font.PLAIN, 18));
            g.setColor(Color.BLACK);
            drawCentered(g, "Final scores", 130);
            int lineY = 165;
            for (Player player : players) {
                drawCentered(g, player.getName() + ": " + player.getScore(), lineY);
                lineY += 28;
            }
        }

        /**
         * Draws text centered left to right on the panel
         *
         * @param g    the graphics to draw with
         * @param text the text to draw
         * @param textY how far down to draw it
         */
        private void drawCentered(Graphics g, String text, int textY) {
            int textWidth = g.getFontMetrics().stringWidth(text);
            g.drawString(text, (getWidth() - textWidth) / 2, textY);
        }
    }
}
