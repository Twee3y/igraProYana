package game;

public enum Difficulty {
    EASY("ЛЕГКО", 0.75, 0.85, 0.85),
    NORMAL("НОРМАЛЬНО", 1.0, 1.0, 1.0),
    HARD("ХАРДКОР", 1.35, 1.2, 1.3);

    public final String label;
    public final double dmgMult;
    public final double speedMult;
    public final double scoreMult;

    Difficulty(String label, double dmgMult, double speedMult, double scoreMult) {
        this.label = label;
        this.dmgMult = dmgMult;
        this.speedMult = speedMult;
        this.scoreMult = scoreMult;
    }
}
