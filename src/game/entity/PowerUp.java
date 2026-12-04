package game.entity;

import game.ui.Fonts;
import game.GamePanel;
import game.PowerUpType;

import java.awt.*;
import java.awt.geom.Ellipse2D;

/** Временный бонус: щит, скорострел, тройной выстрел, магнит. */
public class PowerUp extends Entity {
    public final PowerUpType type;
    public int life = 780;

    public PowerUp(double x, double y, PowerUpType type) {
        super(x, y);
        this.type = type;
    }

    @Override
    public void update(GamePanel game) {
        life--;
        if (life <= 0) kill();
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        double pulse = 20 + Math.sin(game.getTick() * 0.18) * 3.5;
        g.setColor(new Color(type.color.getRed(), type.color.getGreen(), type.color.getBlue(), 65));
        g.fill(new Ellipse2D.Double(x - pulse, y - pulse, pulse * 2, pulse * 2));
        g.setColor(new Color(20, 26, 42));
        g.fillOval((int) x - 15, (int) y - 15, 30, 30);
        g.setColor(type.color);
        g.setStroke(new BasicStroke(2.4f));
        g.drawOval((int) x - 15, (int) y - 15, 30, 30);
        g.setFont(Fonts.get(Font.BOLD, 16));
        int w = g.getFontMetrics().stringWidth(type.symbol);
        g.drawString(type.symbol, (int) x - w / 2, (int) y + 6);
    }
}
