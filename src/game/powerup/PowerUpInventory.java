package game.powerup;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public final class PowerUpInventory {

    private final Map<PowerUp, Integer> quantities =
        new EnumMap<>(PowerUp.class);

    public PowerUpInventory() {
        for (PowerUp powerUp : PowerUp.values()) {
            quantities.put(powerUp, 0);
        }
    }

    public int getQuantity(PowerUp powerUp) {
        return quantities.get(Objects.requireNonNull(powerUp));
    }

    public void add(PowerUp powerUp) {
        quantities.put(powerUp, getQuantity(powerUp) + 1);
    }

    public boolean consume(PowerUp powerUp) {
        int quantity = getQuantity(powerUp);

        if (quantity == 0) {
            return false;
        }

        quantities.put(powerUp, quantity - 1);
        return true;
    }
}
