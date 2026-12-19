package game.powerup;

public enum PowerUp {
    SONAR("Sonar"),
    FREE_SHOT("Free Shot"),
    WEAPON_RELOAD("Weapon Reload");

    private final String displayName;

    PowerUp(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
