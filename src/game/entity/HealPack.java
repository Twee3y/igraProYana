package game.entity;

import game.GamePanel;

import java.awt.*;
import java.awt.geom.Ellipse2D;

/** Аптечка. Лечит немного, появляется редко. */
public class HealPack extends Entity {
    public static final int HEAL_AMOUNT = 20;
    public int life = 900;

    public HealPack(double x, double y) {
        super(x, y);
    }

    @Override
    public void update(GamePanel game) {
        life--;
        if (life <= 0) kill();
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        double pulse = 18 + Math.sin(game.getTick() * 0.15) * 3;
        g.setColor(new Color(50, 255, 120, 60));
        g.fill(new Ellipse2D.Double(x - pulse, y - pulse, pulse * 2, pulse * 2));
        g.setColor(Color.WHITE);
        g.fillRoundRect((int) x - 14, (int) y - 14, 28, 28, 7, 7);
        g.setColor(new Color(30, 210, 80));
        g.fillRect((int) x - 4, (int) y - 10, 8, 20);
        g.fillRect((int) x - 10, (int) y - 4, 20, 8);
    }
}
