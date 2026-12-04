package game.entity;

import game.Config;
import game.GamePanel;

/**
 * Базовый класс боссов: HP, вторая фаза, контактный урон, границы арены.
 */
public abstract class Boss extends Entity {
    protected int hp, maxHp;
    protected boolean phaseTwo = false;
    protected final double radius;
    protected double vx, vy;

    protected Boss(double x, double y, int maxHp, double radius) {
        super(x, y);
        this.hp = maxHp;
        this.maxHp = maxHp;
        this.radius = radius;
    }

    public void takeDamage(GamePanel game, int dmg) {
        if (isDead()) return;
        hp -= dmg;
        if (hp <= 0) {
            kill();
            game.onBossDefeated(this);
        }
    }

    protected void clampToArena() {
        x = Math.max(Config.ARENA_MARGIN + radius, Math.min(Config.WIDTH - Config.ARENA_MARGIN - radius, x));
        y = Math.max(Config.ARENA_TOP + radius, Math.min(Config.HEIGHT - Config.ARENA_MARGIN - radius, y));
    }

    /** Контактный урон игроку с лёгким отбрасыванием (раз в ~0.35 сек). */
    protected void tryContact(GamePanel game, int dmg, String msg, double push) {
        Player p = game.getPlayer();
        if (p.isDashing() || p.getHitInvuln() > 0) return;
        if (Math.hypot(p.getX() - x, p.getY() - y) < radius + 14 && game.getTick() % 22 == 0) {
            game.damagePlayer(dmg, msg);
            double pushAng = Math.atan2(p.getY() - y, p.getX() - x);
            p.addKnock(Math.cos(pushAng) * push, Math.sin(pushAng) * push);
        }
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public boolean isPhaseTwo() {
        return phaseTwo;
    }

    public double getRadius() {
        return radius;
    }
}
