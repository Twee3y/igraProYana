package game.entity;

import game.ui.Fonts;
import game.GamePanel;
import game.sound.SoundEngine;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;

/**
 * Босс 2-го типа: Мега-Гусь на Лимузине. Стреляет самонаводящимися ракетами
 * и выпускает мелких гусят. Во 2-й фазе ускоряется.
 */
public class MegaGooseLimo extends Boss {
    private int rocketCooldown = 150;
    private int spawnCooldown = 220;

    public MegaGooseLimo(double x, double y, int maxHp) {
        super(x, y, maxHp, 62);
    }

    @Override
    public void update(GamePanel game) {
        if (!phaseTwo && hp <= maxHp * 0.55) {
            phaseTwo = true;
            game.shake(26);
            game.addShockwave(x, y, 320, new Color(255, 90, 160));
            game.addFloatingText(x - 110, y - 70, "ГУСЬ ВПАДАЕТ В ГОНКУ! ФАЗА 2!", new Color(255, 90, 160));
            game.playSound(SoundEngine.SoundType.BOSS_SPAWN);
        }

        Player p = game.getPlayer();
        double dx = p.getX() - x, dy = p.getY() - y;
        double dist = Math.max(1, Math.hypot(dx, dy));
        double spd = (phaseTwo ? 2.9 : 2.1) * game.getDifficulty().speedMult;
        vx = (dx / dist) * spd;
        vy = (dy / dist) * spd;
        x += vx;
        y += vy;
        clampToArena();

        // Ракетный залп
        rocketCooldown--;
        if (rocketCooldown <= 0) {
            int n = phaseTwo ? 3 : 2;
            double base = Math.atan2(dy, dx);
            for (int k = 0; k < n; k++) {
                double ang = base + (k - (n - 1) / 2.0) * 0.28;
                game.addBullet(new Bullet(x, y + 20, Math.cos(ang) * 7.5, Math.sin(ang) * 7.5,
                        false, new Color(255, 120, 50), 24, 12, 170, true, 95, 0, 0));
            }
            game.playSound(SoundEngine.SoundType.ROCKET);
            rocketCooldown = phaseTwo ? 120 : 160;
        }

        // Выпуск гусят
        spawnCooldown--;
        if (spawnCooldown <= 0) {
            int alive = 0;
            for (Enemy e : game.getEnemies()) {
                if (e instanceof Gooseling) alive++;
            }
            if (alive < 6) {
                for (int k = 0; k < 2; k++) {
                    double a = game.getRnd().nextDouble() * Math.PI * 2;
                    game.spawnGooseling(x + Math.cos(a) * 60, y + Math.sin(a) * 60);
                }
                game.addFloatingText(x - 40, y - 70, "ГАК! МОИ ГУСЯТА!", Color.ORANGE);
            }
            spawnCooldown = phaseTwo ? 190 : 250;
        }

        tryContact(game, 25, "ЛИМУЗИН ПРИДАВИЛ!", 8);
    }

    @Override
    public void render(GamePanel game, Graphics2D g) {
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(Math.atan2(vy, vx) * 0.35); // слегка поворачивается по движению
        g.scale(1.35, 1.35);

        // Аура
        g.setColor(phaseTwo ? new Color(255, 90, 160, 60) : new Color(255, 220, 80, 45));
        g.fill(new java.awt.geom.Ellipse2D.Double(-55, -45, 110, 90));

        // Кузов лимузина
        g.setColor(new Color(20, 20, 25));
        g.fillRoundRect(-46, -22, 20, 8, 3, 3);
        g.fillRoundRect(26, -22, 20, 8, 3, 3);
        g.fillRoundRect(-46, 14, 20, 8, 3, 3);
        g.fillRoundRect(26, 14, 20, 8, 3, 3);

        g.setColor(new Color(25, 28, 40));
        g.fill(new RoundRectangle2D.Double(-44, -17, 88, 34, 12, 12));
        // Золотая отделка
        g.setColor(new Color(255, 205, 60));
        g.fillRect(-44, -4, 88, 3);
        // Окна
        g.setColor(new Color(140, 200, 255, 200));
        g.fillRoundRect(-30, -12, 14, 10, 3, 3);
        g.fillRoundRect(-10, -12, 14, 10, 3, 3);
        g.fillRoundRect(10, -12, 14, 10, 3, 3);
        // Фары
        g.setColor(new Color(255, 250, 180));
        g.fillRect(40, -12, 4, 5);
        g.fillRect(40, 7, 4, 5);

        // Гусь с короной над крышей
        drawGooseHead(g, -6, -24);
        g.setColor(new Color(255, 215, 0));
        g.fillPolygon(new int[]{-14, -9, -4, 1, 6, 11}, new int[]{-32, -40, -32, -40, -32, -40}, 6);

        g.setTransform(old);

        g.setFont(Fonts.get(Font.BOLD, 20));
        String title = phaseTwo ? "МЕГА-ГУСЬ [ТУРБО]" : "МЕГА-ГУСЬ НА ЛИМУЗИНЕ";
        g.setColor(phaseTwo ? new Color(255, 120, 180) : new Color(255, 230, 70));
        int w = g.getFontMetrics().stringWidth(title);
        g.drawString(title, (int) x - w / 2, (int) y - 80);
    }

    private void drawGooseHead(Graphics2D g, int ox, int oy) {
        g.setColor(new Color(245, 248, 255));
        g.fillOval(ox - 12, oy - 9, 20, 17);
        g.setColor(Color.WHITE);
        g.fillRoundRect(ox + 3, oy - 5, 14, 10, 6, 6);
        g.setColor(new Color(255, 140, 0));
        g.fillPolygon(new int[]{ox + 15, ox + 27, ox + 15}, new int[]{oy - 4, oy, oy + 4}, 3);
        g.setColor(Color.BLACK);
        g.fillOval(ox + 11, oy - 4, 3, 3);
    }
}
