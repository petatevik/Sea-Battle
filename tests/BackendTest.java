import game.board.*;
import game.player.*;
import game.ship.*;
import game.weapon.*;

import java.lang.reflect.Field;
import java.util.*;

public class BackendTest {

    private static final Field BOARD_FIELD;

    static {
        try {
            BOARD_FIELD = Computer.class.getDeclaredField("computerBoard");
            BOARD_FIELD.setAccessible(true);
        } catch (ReflectiveOperationException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private static Board board(Computer game) throws Exception {
        return (Board) BOARD_FIELD.get(game);
    }

    private static Computer fixture(int[][] ships) throws Exception {
        Computer game = new Computer();
        Board b = board(game);
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                b.getCell(r, c).setStatus(CellStatus.EMPTY);
            }
        }
        for (int[] p : ships) {
            b.getCell(p[0], p[1]).setStatus(CellStatus.SHIP);
        }
        return game;
    }

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static void randomBoards() throws Exception {
        for (int t = 0; t < 1000; t++) {
            Computer game = new Computer();
            Board b = board(game);
            int n = Board.getBoardSize(), id = 0;
            int[][] ids = new int[n][n];
            int[] count = new int[5];

            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    check(game.getVisibleBoard()[r][c] == '~',
                            "Hidden ship leaked");
                    if (b.getCell(r, c).getStatus() != CellStatus.SHIP ||
                        ids[r][c] != 0) {
                        continue;
                    }

                    id++;
                    List<int[]> ship = new ArrayList<>();
                    ship.add(new int[]{r, c});
                    ids[r][c] = id;

                    for (int k = 0; k < ship.size(); k++) {
                        for (int[] d : new int[][]{
                            {-1, 0}, {1, 0}, {0, -1}, {0, 1}
                        }) {
                            int nr = ship.get(k)[0] + d[0];
                            int nc = ship.get(k)[1] + d[1];

                            if (b.isInBounds(nr, nc) &&
                                ids[nr][nc] == 0 &&
                                b.getCell(nr, nc).getStatus() == CellStatus.SHIP) {
                                ids[nr][nc] = id;
                                ship.add(new int[]{nr, nc});
                            }
                        }
                    }

                    check(ship.size() <= 4, "Ship too large");
                    count[ship.size()]++;
                    boolean sameRow = true, sameCol = true;
                    for (int[] p : ship) {
                        sameRow &= p[0] == r;
                        sameCol &= p[1] == c;
                    }
                    check(sameRow || sameCol, "Bent ship");
                }
            }

            check(Arrays.equals(count, new int[]{0, 4, 3, 2, 1}),
                "Incorrect fleet");

            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    if (ids[r][c] == 0) continue;
                    for (int dr = -1; dr <= 1; dr++) {
                        for (int dc = -1; dc <= 1; dc++) {
                            int nr = r + dr, nc = c + dc;
                            if (b.isInBounds(nr, nc)) {
                                check(ids[nr][nc] == 0 ||
                                    ids[nr][nc] == ids[r][c],
                                    "Ships touch");
                            }
                        }
                    }
                }
            }
        }
    }

    private static void ordinaryShots() throws Exception {
        Computer g = fixture(new int[][]{
            {0, 0}, {0, 1}, {0, 2}, {0, 3}, {7, 7}
        });

        check(g.takeShot(-1, 0) == ShotResult.INVALID_COORDINATES, "Bounds");
        check(g.getSteps() == 0, "Invalid shot counted");
        check(g.takeShot(0, 0) == ShotResult.HIT, "Hit");
        check(g.takeShot(0, 0) == ShotResult.ALREADY_SHOT, "Repeat");
        check(g.getSteps() == 1, "Repeat counted");
        check(g.takeShot(0, 3) == ShotResult.HIT, "Non-sequential hit");
        check(g.takeShot(0, 2) == ShotResult.HIT, "Partial ship");
        check(g.getVisibleBoard()[1][0] == '~', "Premature reveal");

        check(g.takeShot(0, 1) == ShotResult.SHIP_DESTROYED, "Sink");

        char[][] visible = g.getVisibleBoard();
        for (int c = 0; c <= 4; c++) {
            check(visible[1][c] == 'O', "Missing surrounding reveal");
        }
        check(visible[0][4] == 'O', "Missing end reveal");
        check(g.takeShot(1, 0) == ShotResult.ALREADY_SHOT,
            "Auto-revealed cell target");
        check(g.getSteps() == 4, "Wrong step count");

        visible[7][7] = 'X';
        check(g.getVisibleBoard()[7][7] == '~', "Snapshot mutable leak");
        check(g.takeShot(7, 7) == ShotResult.SHIP_DESTROYED,
            "Single-cell ship");
        check(g.allShipsDestroyed(), "Victory condition");
        check(g.takeShot(4, 4) == ShotResult.GAME_OVER, "Post-victory shot");
        check(g.getSteps() == 5, "Post-victory step counted");
    }

    private static void weapons() throws Exception {
        Computer g = fixture(new int[][]{
            {0, 0}, {0, 1}, {7, 7}
        });

        check(g.fireWeapon(null, 0, 0) == ShotResult.INVALID_WEAPON,
            "Null weapon");

        check(g.fireWeapon(new Weapon2x2(), 7, 7) ==
            ShotResult.INVALID_COORDINATES, "Square bounds");
        check(g.getRemainingWeapons(Weapon.Kind.SQUARE_2) == 1,
            "Invalid square consumed");

        check(g.fireWeapon(new Weapon2x2(), 0, 0) ==
            ShotResult.SHIP_DESTROYED, "Square sinks ship");
        check(g.getRemainingWeapons(Weapon.Kind.SQUARE_2) == 0,
            "Square not consumed");
        check(g.getSteps() == 1, "Area attack step count");
        check(g.getVisibleBoard()[1][2] == 'O', "Area attack auto reveal");

        check(g.fireWeapon(new Weapon2x2(), 4, 4) ==
            ShotResult.WEAPON_UNAVAILABLE, "Weapon reuse");
        check(g.fireWeapon(new Weapon3x3(), 3, 3) == ShotResult.MISS,
            "3x3 missed water");
        check(g.getSteps() == 2, "3x3 step count");

        for (int r = 3; r < 6; r++) {
            for (int c = 3; c < 6; c++) {
                check(g.getVisibleBoard()[r][c] == 'O', "3x3 missing cell");
            }
        }

        check(g.getVisibleBoard()[3][6] == '~', "3x3 affected outside area");
        check(g.fireWeapon(new Weapon1x8(), 7, 1) ==
            ShotResult.INVALID_COORDINATES, "Line bounds");
        check(g.getRemainingWeapons(Weapon.Kind.LINE) == 1,
            "Invalid line consumed");
        check(g.fireWeapon(new Weapon1x8(), 7, 0) ==
            ShotResult.SHIP_DESTROYED, "Row attack");
        for (int c = 0; c < 8; c++) {
            check(g.getVisibleBoard()[7][c] != '~', "Row missing cell");
        }
        check(g.allShipsDestroyed(), "Area attack victory");

        Computer vertical = fixture(new int[][]{{0, 7}, {7, 0}});
        check(vertical.fireWeapon(new Weapon1x8(ShipOrientation.VERTICAL),
            0, 7) == ShotResult.SHIP_DESTROYED, "Column attack");
        for (int r = 0; r < 8; r++) {
            check(vertical.getVisibleBoard()[r][7] != '~',
                "Column missing cell");
        }
        check(vertical.fireWeapon(new Weapon1x8(), 7, 0) ==
            ShotResult.WEAPON_UNAVAILABLE, "Line inventory shared");

        Computer repeated = fixture(new int[][]{{7, 7}});
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 2; c++) {
                repeated.takeShot(r, c);
            }
        }
        check(repeated.fireWeapon(new Weapon2x2(), 0, 0) ==
            ShotResult.ALREADY_SHOT, "Entire area already revealed");
        check(repeated.getSteps() == 4, "Repeated area counted");
        check(repeated.getRemainingWeapons(Weapon.Kind.SQUARE_2) == 1,
            "Repeated area consumed");

        Computer multi = fixture(new int[][]{{0, 0}, {0, 2}, {7, 7}});
        check(multi.fireWeapon(new Weapon3x3(), 0, 0) ==
            ShotResult.SHIP_DESTROYED, "Multiple ships sunk");
        check(multi.getVisibleBoard()[0][0] == 'X' &&
            multi.getVisibleBoard()[0][2] == 'X', "Area simultaneous hits");
        check(multi.getSteps() == 1, "Multiple hits counted once");
    }

    public static void main(String[] args) throws Exception {
        randomBoards();
        ordinaryShots();
        weapons();
        try {
            new Board().getCell(8, 0);
            throw new AssertionError("No bounds exception");
        } catch (OutOfBoundsException expected) {
            // Expected.
        }
        System.out.println("All backend tests passed (including 1,000 random boards).");
    }
}
