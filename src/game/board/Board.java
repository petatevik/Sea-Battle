package game.board;

public class Board {

    private static final int BOARD_SIZE = 8;
    private final Cell[][] cells = new Cell[BOARD_SIZE][BOARD_SIZE];

    public Board() {
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                cells[row][col] = new Cell();
            }
        }
    }

    public static int getBoardSize() {
        return BOARD_SIZE;
    }

    public boolean isInBounds(int row, int col) {
        return row >= 0 && row < BOARD_SIZE &&
               col >= 0 && col < BOARD_SIZE;
    }

    public Cell getCell(int row, int col) {
        if (!isInBounds(row, col)) {
            throw new OutOfBoundsException("Cell is outside the board.");
        }
        return cells[row][col];
    }

    public boolean allShipsDestroyed() {
        for (Cell[] row : cells) {
            for (Cell cell : row) {
                if (cell.getStatus() == CellStatus.SHIP) {
                    return false;
                }
            }
        }
        return true;
    }

    // Returns a fresh snapshot. Hidden ships are never exposed.
    public char[][] getVisibleBoard() {
        char[][] result = new char[BOARD_SIZE][BOARD_SIZE];

        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                result[row][col] = getSymbol(cells[row][col], false);
            }
        }
        return result;
    }

    private char getSymbol(Cell cell, boolean showShips) {
        switch (cell.getStatus()) {
            case HIT: return 'X';
            case MISS: return 'O';
            case SHIP: return showShips ? 'S' : '~';
            default: return '~';
        }
    }

    // Optional console/debug display.
    public void display(boolean showShips) {
        for (Cell[] row : cells) {
            for (Cell cell : row) {
                System.out.print(getSymbol(cell, showShips) + " ");
            }
            System.out.println();
        }
    }
}
