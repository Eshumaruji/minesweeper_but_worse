/** The three ways a board can be played. */
public enum GameMode{
    CLASSIC("Classic", "No timer. Clear the board at your own pace."),
    SPEEDRUN("Speedrun", "The clock counts up from your first click. Best times are saved."),
    TIMED("Timed", "Beat the countdown, or every mine blows up.");

    private final String label;
    private final String description;

    GameMode(String label, String description){
        this.label = label;
        this.description = description;
    }

    public String getLabel(){ return label; }
    public String getDescription(){ return description; }
}
