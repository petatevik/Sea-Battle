package game.weapon;

import game.board.Board;
import game.ship.ShipOrientation;
import java.util.Objects;

public class Weapon1x8 extends Weapon {

    public Weapon1x8() {
        this(ShipOrientation.HORIZONTAL);
    }

    public Weapon1x8(ShipOrientation orientation) {
        super(
            Kind.LINE,
            Objects.requireNonNull(orientation) == ShipOrientation.HORIZONTAL
                ? 1 : Board.getBoardSize(),
            orientation == ShipOrientation.HORIZONTAL
                ? Board.getBoardSize() : 1
        );
    }
}
