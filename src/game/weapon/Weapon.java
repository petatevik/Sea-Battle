package game.weapon;

// Weapons describe an attack's shape. Computer resolves all hits centrally.
public abstract class Weapon {

    public enum Kind {
        LINE,
        SQUARE_2,
        SQUARE_3
    }

    private final Kind kind;
    private final int rows;
    private final int columns;

    Weapon(Kind kind, int rows, int columns) {
        this.kind = kind;
        this.rows = rows;
        this.columns = columns;
    }

    public final Kind getKind() {
        return kind;
    }

    public final int getRows() {
        return rows;
    }

    public final int getColumns() {
        return columns;
    }
}
