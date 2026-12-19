package game.player;

// For an area attack, SHIP_DESTROYED takes precedence over HIT,
// and HIT takes precedence over MISS.
public enum ShotResult {
    HIT,
    MISS,
    SHIP_DESTROYED,
    ALREADY_SHOT,
    INVALID_COORDINATES,
    INVALID_WEAPON,
    WEAPON_UNAVAILABLE,
    POWER_UP_UNAVAILABLE,
    GAME_OVER
}
