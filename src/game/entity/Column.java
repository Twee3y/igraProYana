package game.entity;

import game.GamePanel;
import game.sound.SoundEngine;

import java.awt.*;
import java.awt.geom.Ellipse2D;

/** Разрушаемая колонна-укрытие: блокирует пули и банки масла. */
public class Column extends Entity {
    public final double radius = 30;
    public int hp = 90;
    public final int maxHp = 90;

    public Column(double x, double y) {
        super(x, y);
    }

    public void takeDamage(GamePanel game, int dmg) {
        if (isDead()) return;
        hp -= dmg;
        game.spawnParticles(x, y, 5, new Color(160, 160, 170));
        if (hp <= 0) {
            kill();
            game.spawnParticles(x, y, 28, new Color(140, 140, 150));
            game.playSound(SoundEngine.SoundType.EXPLOSION);
            game.addFloatingText(x, y - 20, "УКРЫТИЕ РАЗРУШЕНО", new Color(200, 200, 210));
        }
    }

    @Override
    public void update(GamePanel game) {
        // Колонна статична
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        g.setColor(new Color(95, 100, 118));
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
        g.setColor(new Color(125, 130, 148));
        g.fill(new Ellipse2D.Double(x - radius * 0.72, y - radius * 0.72, radius * 1.44, radius * 1.44));
        // Трещины по мере повреждений
        int cracks = (int) Math.ceil((1.0 - (double) hp / maxHp) * 5);
        g.setColor(new Color(55, 58, 70));
        g.setStroke(new BasicStroke(2f));
        for (int i = 0; i < cracks; i++) {
            double a = i * 2.3 + x;
            g.drawLine((int) x, (int) y,
                    (int) (x + Math.cos(a) * radius * 0.8), (int) (y + Math.sin(a) * radius * 0.8));
        }
        g.setColor(new Color(60, 64, 78));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }
}
