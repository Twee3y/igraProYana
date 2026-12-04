package game;

import game.entity.Player;

import java.awt.Color;

/**
 * Карточки прокачки между волнами (как в Vampire Survivors / Brotato).
 */
public enum UpgradeType {
    ARMOR_VEST("БРОНЕЖИЛЕТ", "+25 к макс. HP и полное лечение", new Color(90, 255, 140), true) {
        @Override
        public void applyTo(Player p) {
            p.addMaxHp(25);
            p.fullHeal();
        }
    },
    LONG_BARRELS("ДЛИННЫЕ СТВОЛЫ", "Пули пробивают врагов насквозь", new Color(255, 205, 60), false) {
        @Override
        public void applyTo(Player p) {
            p.setPiercing(true);
        }
    },
    LIGHT_SNEAKERS("ЛЕГКИЕ КЕДЫ", "+15% к скорости, иммунитет к маслу", new Color(0, 230, 255), false) {
        @Override
        public void applyTo(Player p) {
            p.addSpeedMult(0.15);
            p.setOilImmune(true);
        }
    },
    FAST_LEGS("БЫСТРЫЕ НОГИ", "Откат рывка сокращается на 30%", new Color(175, 100, 255), true) {
        @Override
        public void applyTo(Player p) {
            p.multiplyDashCooldown(0.7);
        }
    },
    RICOCHET("РИКОШЕТ", "Пули 1 раз отскакивают от стен арены", new Color(255, 80, 180), false) {
        @Override
        public void applyTo(Player p) {
            p.setRicochet(true);
        }
    };

    public final String label;
    public final String description;
    public final Color color;
    private final boolean repeatable;

    UpgradeType(String label, String description, Color color, boolean repeatable) {
        this.label = label;
        this.description = description;
        this.color = color;
        this.repeatable = repeatable;
    }

    public boolean canPick(Player p) {
        return repeatable || !p.hasUpgrade(this);
    }

    public abstract void applyTo(Player p);
}
