package game;

import java.awt.Color;

public enum PowerUpType {
    SHIELD("ЩИТ x3", new Color(0, 230, 255), "S"),
    RAPID_FIRE("СКОРОСТРЕЛ", new Color(255, 175, 40), "R"),
    SHOTGUN("ТРОЙНОЙ ВЫСТРЕЛ", new Color(255, 80, 180), "T"),
    MAGNET("МАГНИТ", new Color(175, 100, 255), "M");

    public final String label;
    public final Color color;
    public final String symbol;

    PowerUpType(String label, Color color, String symbol) {
        this.label = label;
        this.color = color;
        this.symbol = symbol;
    }
}
