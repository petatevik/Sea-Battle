package game.session;

import game.weapon.Weapon;
import game.powerup.PowerUp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

public final class BonusManager {

    public enum Bonus {
        THREE_SHIPS(3, 3, null, null, "+3 steps"),
        FIVE_SHIPS(5, 0, null, PowerUp.WEAPON_RELOAD, "+1 Weapon Reload"),
        SEVEN_SHIPS(7, 3, null, null, "+3 steps"),
        NINE_SHIPS(9, 0, Weapon.Kind.SQUARE_3, null, "+1 extra 3x3 weapon");

        private final int milestone;
        private final int extraSteps;
        private final Weapon.Kind weaponKind;
        private final PowerUp powerUp;
        private final String description;

        Bonus(
            int milestone, int extraSteps,
            Weapon.Kind weaponKind, PowerUp powerUp, String description
        ) {
            this.milestone = milestone;
            this.extraSteps = extraSteps;
            this.weaponKind = weaponKind;
            this.powerUp = powerUp;
            this.description = description;
        }

        public int getMilestone() {
            return milestone;
        }

        public int getExtraSteps() {
            return extraSteps;
        }

        public Weapon.Kind getWeaponKind() {
            return weaponKind;
        }

        public PowerUp getPowerUp() {
            return powerUp;
        }

        public String getDescription() {
            return description;
        }
    }

    private final EnumSet<Bonus> claimed = EnumSet.noneOf(Bonus.class);

    // Checks all milestones so a multi-ship attack cannot skip a bonus.
    public List<Bonus> unlock(int shipsDestroyed) {
        List<Bonus> newlyUnlocked = new ArrayList<>();

        for (Bonus bonus : Bonus.values()) {
            if (shipsDestroyed >= bonus.getMilestone() &&
                claimed.add(bonus)) {
                newlyUnlocked.add(bonus);
            }
        }

        return Collections.unmodifiableList(newlyUnlocked);
    }

    // Null means that every milestone has already been reached.
    public Bonus getNextBonus() {
        for (Bonus bonus : Bonus.values()) {
            if (!claimed.contains(bonus)) {
                return bonus;
            }
        }
        return null;
    }
}
