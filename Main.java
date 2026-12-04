import java.awt.EventQueue;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.UIManager;

/** Entry point: one window that swaps between the Home screen and the game board. */
public class Main{
    private static final String APP_TITLE = "Minesweeper";

    private static JFrame frame;
    private static HomePanel homePanel;
    private static GameBoard currentBoard;

    public static void main(String[] args){
        EventQueue.invokeLater(() -> {
            try{
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            frame = new JFrame(APP_TITLE);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            homePanel = new HomePanel(Main::startGame);
            showHome();
            frame.setVisible(true);
        });
    }

    private static void startGame(Difficulty difficulty, GameMode mode){
        if(currentBoard != null) currentBoard.shutdown();
        currentBoard = new GameBoard(difficulty, mode, Main::showHome);
        show(currentBoard, APP_TITLE + " - " + mode.getLabel() + " - " + difficulty.getLabel());
    }

    private static void showHome(){
        if(currentBoard != null){
            currentBoard.shutdown();   // stops the timer and any running explosion
            currentBoard = null;
        }
        homePanel.refreshScores();     // pick up a new Speedrun record
        show(homePanel, APP_TITLE);
    }

    /** Swaps the window content and resizes the window to fit it. */
    private static void show(JComponent content, String title){
        frame.setTitle(title);
        frame.setResizable(true);      // pack first, lock the size afterwards
        frame.setContentPane(content);
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.revalidate();
        frame.repaint();
    }
}
