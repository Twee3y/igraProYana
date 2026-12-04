package game.ui;

import java.awt.Font;
import java.util.HashMap;
import java.util.Map;

/**
 * Кэш шрифтов: создание new Font() в горячем цикле отрисовки — дорогая операция.
 */
public final class Fonts {

    private static final Map<String, Font> CACHE = new HashMap<>();

    private Fonts() {
    }

    public static Font get(int style, int size) {
        String key = style + "/" + size;
        Font f = CACHE.get(key);
        if (f == null) {
            f = new Font("SansSerif", style, size);
            CACHE.put(key, f);
        }
        return f;
    }
}
