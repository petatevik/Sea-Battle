package game.board;

import java.util.Objects;

public class Cell {

    private CellStatus status = CellStatus.EMPTY;

    public CellStatus getStatus() {
        return status;
    }

    public void setStatus(CellStatus status) {
        this.status = Objects.requireNonNull(status);
    }

    // A cell is revealed if it is a hit or known water.
    // Deriving this from status prevents contradictory states.
    public boolean isShot() {
        return status == CellStatus.HIT ||
               status == CellStatus.MISS;
    }
}
