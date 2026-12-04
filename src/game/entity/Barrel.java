package game.entity;

import game.ui.Fonts;
import game.GamePanel;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Взрывная бочка: выстрел в неё вызывает большой взрыв по площади. */
public class Barrel extends Entity {
    public Barrel(double x, double y) {
        super(x, y);
    }

    @Override
    public void update(GamePanel game) {
        // Бочка статична
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        double pulse = Math.sin(game.getTick() * 0.12 + x) * 0.5 + 0.5;
        g.setColor(new Color(255, 60, 30, (int) (50 + pulse * 40)));
        g.fillOval((int) x - 26, (int) y - 26, 52, 52);

        g.setColor(new Color(190, 45, 30));
        g.fill(new RoundRectangle2D.Double(x - 14, y - 18, 28, 36, 8, 8));
        g.setColor(new Color(255, 200, 40));
        g.fillRect((int) x - 14, (int) y - 6, 28, 6);
        g.setColor(new Color(60, 20, 15));
        g.fillRect((int) x - 14, (int) y - 18, 28, 4);
        g.fillRect((int) x - 14, (int) y + 14, 28, 4);
        g.setColor(Color.WHITE);
        g.setFont(Fonts.get(Font.BOLD, 14));
        g.drawString("!", (int) x - 3, (int) y + 12);
    }
}
