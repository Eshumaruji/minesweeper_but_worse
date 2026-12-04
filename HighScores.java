import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.prefs.Preferences;

/**
 * Best Speedrun time (in milliseconds) per difficulty, saved with java.util.prefs.Preferences
 * so it survives restarts. If the preferences store is unavailable, times are still kept in
 * memory for the current session.
 */
public final class HighScores{
    private static final Map<Difficulty, Long> MEMORY = new EnumMap<>(Difficulty.class);
    private static final Preferences PREFS = openPreferences();

    private HighScores(){}

    private static Preferences openPreferences(){
        try{
            return Preferences.userRoot().node("hexMinesweeper");
        } catch(Exception e){
            return null;
        }
    }

    private static String key(Difficulty difficulty){
        return difficulty.name().toLowerCase(Locale.ROOT) + "BestMillis";
    }

    /** Returns the best time in milliseconds, or -1 if there is none yet. */
    public static synchronized long getBest(Difficulty difficulty){
        long best = -1L;
        if(PREFS != null){
            try{
                best = PREFS.getLong(key(difficulty), -1L);
            } catch(Exception ignored){}
        }
        Long remembered = MEMORY.get(difficulty);
        if(remembered != null && (best < 0 || remembered < best)) best = remembered;
        return best;
    }

    /** Stores the time if it beats the saved one. Returns true when it is a new best. */
    public static synchronized boolean submit(Difficulty difficulty, long millis){
        long time = Math.max(1L, millis);
        long best = getBest(difficulty);
        if(best >= 0 && time >= best) return false;
        MEMORY.put(difficulty, time);
        if(PREFS != null){
            try{
                PREFS.putLong(key(difficulty), time);
                PREFS.flush();
            } catch(Exception ignored){}
        }
        return true;
    }
}
