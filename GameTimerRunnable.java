import java.util.Locale;
import javax.swing.SwingUtilities;

/**
 * Background clock for Speedrun (counts up) and Timed (counts down) modes.
 * The worker thread never touches Swing directly: every callback is posted with
 * SwingUtilities.invokeLater and skipped if the timer was stopped in the meantime.
 */
public class GameTimerRunnable implements Runnable{
    public static final int TICK_MS = 100;

    /** Callbacks are always delivered on the Swing event thread. */
    public interface Listener{
        void onTick(long elapsedMillis);
        void onTimeUp();
    }

    private final GameMode mode;
    private final long limitMillis;
    private final Listener listener;
    private final long startNanos = System.nanoTime();
    private volatile boolean running = true;

    public GameTimerRunnable(GameMode mode, long limitMillis, Listener listener){
        this.mode = mode;
        this.limitMillis = limitMillis;
        this.listener = listener;
    }

    /** Asks the worker to stop. Safe to call from any thread, any number of times. */
    public void stop(){ running = false; }

    public boolean isRunning(){ return running; }

    public long getElapsedMillis(){
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    @Override
    public void run(){
        while(running){
            final long elapsed = getElapsedMillis();
            if(mode == GameMode.TIMED && elapsed >= limitMillis){
                SwingUtilities.invokeLater(() -> {
                    if(!running) return;      // stopped (win / reset / home) before this ran
                    running = false;
                    listener.onTimeUp();
                });
                return;
            }
            SwingUtilities.invokeLater(() -> {
                if(running) listener.onTick(elapsed);
            });
            try{
                Thread.sleep(TICK_MS);
            } catch(InterruptedException e){
                return;
            }
        }
    }

    /** Formats milliseconds as mm:ss.t (for example 01:23.4). */
    public static String format(long millis){
        long tenths = Math.max(0L, millis) / 100L;
        long minutes = tenths / 600L;
        long seconds = (tenths / 10L) % 60L;
        return String.format(Locale.ROOT, "%02d:%02d.%d", minutes, seconds, tenths % 10L);
    }
}
