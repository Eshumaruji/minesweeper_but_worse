import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

/**
 * Domino-style chain reaction: reveals every remaining mine in expanding waves, ordered by
 * hexagonal distance from the origin cell.
 *
 * The worker thread only sleeps and schedules. Each wave is revealed inside invokeLater, so the
 * game model is only ever modified on the Swing event thread. Every step re-checks the game's
 * generation id; New Game, Home and board shutdown bump it, which makes a stale animation do
 * nothing at all to the new board.
 */
public class MineExplosionRunnable implements Runnable{
    public static final int WAVE_DELAY_MS = 70;

    private final MinesweeperGame game;
    private final int generation;
    private final List<List<int[]>> waves;
    private final Consumer<List<int[]>> onWave;
    private final Runnable onFinished;

    /** Must be created on the event thread, right when the game is lost. */
    public MineExplosionRunnable(MinesweeperGame game, int originRow, int originCol,
                                 Consumer<List<int[]>> onWave, Runnable onFinished){
        this.game = game;
        this.generation = game.getGeneration();
        this.waves = game.computeExplosionWaves(originRow, originCol);
        this.onWave = onWave;
        this.onFinished = onFinished;
    }

    private boolean isStale(){
        return game.getGeneration() != generation;
    }

    @Override
    public void run(){
        try{
            for(List<int[]> wave : waves){
                if(wave.isEmpty()) continue;
                if(isStale() || Thread.currentThread().isInterrupted()) return;
                SwingUtilities.invokeLater(() -> {
                    if(isStale()) return;
                    game.revealMines(wave);
                    onWave.accept(wave);      // caller repaints the board
                });
                Thread.sleep(WAVE_DELAY_MS);
            }
            SwingUtilities.invokeLater(() -> {
                if(!isStale()) onFinished.run();
            });
        } catch(InterruptedException e){
            Thread.currentThread().interrupt();
        }
    }
}
