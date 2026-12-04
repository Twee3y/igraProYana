package game;

/**
 * Глобальные константы игры. Мир рассчитан на 1600x900 (16:9) и масштабируется на весь экран.
 */
public final class Config {
    public static final int WIDTH = 1600;
    public static final int HEIGHT = 900;
    public static final int ARENA_TOP = 100;
    public static final int ARENA_MARGIN = 40;

    // Диглы: 14 патронов = 7 залпов по 2 ствола, перезарядка ~1.1 сек
    public static final int MAG_SIZE = 14;
    public static final int RELOAD_TICKS = 68;

    // Рывок: осознанное спасение, а не спам
    public static final int DASH_COOLDOWN = 95;
    public static final int DASH_DURATION = 11;
    public static final double DASH_SPEED = 20.0;

    // Ульта «Шквал Диглов»
    public static final int ULT_MAX_CHARGE = 100;
    public static final int ULT_DURATION = 130;

    // «Двойной залп» на ПКМ
    public static final int DOUBLE_SHOT_COOLDOWN = 130;

    private Config() {
    }
}
