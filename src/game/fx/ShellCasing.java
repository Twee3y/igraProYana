package game.fx;

public class ShellCasing {
    public double x, y, vx, vy, angle, vAngle;
    public int life = 45;

    public ShellCasing(double x, double y, double vx, double vy, double vAngle) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.vAngle = vAngle;
    }

    public boolean update() {
        x += vx;
        y += vy;
        vx *= 0.90;
        vy *= 0.90;
        angle += vAngle;
        vAngle *= 0.92;
        life--;
        return life <= 0;
    }
}
