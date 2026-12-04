/** Board presets together with the Timed-mode countdown for each one. */
public enum Difficulty{
    BEGINNER("Beginner", 9, 9, 10, 60),
    INTERMEDIATE("Intermediate", 16, 16, 40, 180),
    EXPERT("Expert", 16, 30, 99, 300);

    private final String label;
    private final int rows;
    private final int cols;
    private final int mines;
    private final int timeLimitSeconds;

    Difficulty(String label, int rows, int cols, int mines, int timeLimitSeconds){
        this.label = label;
        this.rows = rows;
        this.cols = cols;
        this.mines = mines;
        this.timeLimitSeconds = timeLimitSeconds;
    }

    public String getLabel(){ return label; }
    public int getRows(){ return rows; }
    public int getCols(){ return cols; }
    public int getMines(){ return mines; }
    public int getTimeLimitSeconds(){ return timeLimitSeconds; }
    public long getTimeLimitMillis(){ return timeLimitSeconds * 1000L; }
}
