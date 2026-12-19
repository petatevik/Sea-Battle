package game.ui;

import game.board.Board;

enum AttackMode {
    STANDARD("Standard shot", "Select any unrevealed cell.", 1, 1),
    ROW("Row sweep", "Select any cell in the row.", 1, Board.getBoardSize()),
    COLUMN("Column sweep", "Select any cell in the column.", Board.getBoardSize(), 1),
    SQUARE_2("2 × 2 strike", "Select the upper-left cell of the area.", 2, 2),
    SQUARE_3("3 × 3 strike", "Select the upper-left cell of the area.", 3, 3),
    SONAR("Sonar", "Select the upper-left cell of a scan.", 3, 3),
    FREE_SHOT("Free shot", "Select a cell without spending a step.", 1, 1);

    final String title;
    final String hint;
    final int rows;
    final int cols;

    AttackMode(String title, String hint, int rows, int cols) {
        this.title = title;
        this.hint = hint;
        this.rows = rows;
        this.cols = cols;
    }

    int anchorRow(int row) {
        return this == COLUMN ? 0 : row;
    }

    int anchorCol(int col) {
        return this == ROW ? 0 : col;
    }
}
