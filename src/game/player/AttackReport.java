package game.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable result of one attack. Counts only newly targeted cells,
 * never previously revealed cells or automatically revealed water.
 */
public final class AttackReport {

    private final ShotResult result;
    private final int hitCells;
    private final int missedCells;
    private final List<Integer> destroyedShipSizes;

    private AttackReport(
        ShotResult result, int hitCells, int missedCells, List<Integer> destroyedShipSizes
    ) {
        this.result = result;
        this.hitCells = hitCells;
        this.missedCells = missedCells;
        this.destroyedShipSizes = Collections.unmodifiableList(
            new ArrayList<>(destroyedShipSizes)
        );
    }

    public static AttackReport rejected(ShotResult result) {
        if (result == null || result == ShotResult.HIT ||
            result == ShotResult.MISS ||
            result == ShotResult.SHIP_DESTROYED) {
            throw new IllegalArgumentException("Expected a rejected result.");
        }
        return new AttackReport(result, 0, 0, Collections.emptyList());
    }

    static AttackReport accepted(
        int hitCells, int missedCells, List<Integer> destroyedShipSizes
    ) {
        if (hitCells < 0 || missedCells < 0 ||
            hitCells + missedCells == 0 ||
            destroyedShipSizes.size() > hitCells) {
            throw new IllegalArgumentException("Invalid attack counts.");
        }

        ShotResult result = !destroyedShipSizes.isEmpty()
            ? ShotResult.SHIP_DESTROYED
            : hitCells > 0 ? ShotResult.HIT : ShotResult.MISS;

        return new AttackReport(
            result, hitCells, missedCells, destroyedShipSizes
        );
    }

    public ShotResult getResult() {
        return result;
    }

    public int getHitCells() {
        return hitCells;
    }

    public int getMissedCells() {
        return missedCells;
    }

    public int getDestroyedShips() {
        return destroyedShipSizes.size();
    }

    public List<Integer> getDestroyedShipSizes() {
        return destroyedShipSizes;
    }

    public boolean isAccepted() {
        return hitCells + missedCells > 0;
    }
}
