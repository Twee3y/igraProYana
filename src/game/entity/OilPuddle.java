package game.entity;

import game.GamePanel;

import java.awt.*;
import java.awt.geom.Ellipse2D;

/** Лужа подсолнечного масла. Во 2-й фазе ЯНа лужи «кипят» и жгут игрока. */
public class OilPuddle extends Entity {
    public final double radius;
    public int life = 540;
    public final boolean burning;

    public OilPuddle(double x, double y, double radius, boolean burning) {
        super(x, y);
        this.radius = radius;
        this.burning = burning;
    }

    @Override
    public void update(GamePanel game) {
        life--;
        if (life <= 0) kill();
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        float alpha = Math.min(0.75f, life / 120f);
        g.setColor(new Color(245, 195, 20, (int) (alpha * 180)));
        g.fill(new Ellipse2D.Double(x - radius, y - radius * 0.85, radius * 2, radius * 1.7));
        if (burning) {
            double flick = 0.75 + Math.sin(game.getTick() * 0.4 + x) * 0.25;
            g.setColor(new Color(255, 110, 20, (int) (alpha * 130 * flick)));
            g.fill(new Ellipse2D.Double(x - radius * 0.85, y - radius * 0.72, radius * 1.7, radius * 1.44));
        }
        g.setColor(burning ? new Color(255, 170, 60, (int) (alpha * 220)) : new Color(255, 240, 120, (int) (alpha * 220)));
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Double(x - radius * 0.7, y - radius * 0.55, radius * 1.4, radius * 1.1));
    }
}
