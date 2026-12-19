package game.player;

import game.board.Board;
import game.board.Cell;
import game.board.CellStatus;
import game.board.InvalidPlacementException;
import game.ship.ShipOrientation;
import game.ship.ShipType;
import game.weapon.Weapon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class Computer {

    private static final ShipType[] FLEET = {
        ShipType.FOUR_BY_ONE,
        ShipType.THREE_BY_ONE, ShipType.THREE_BY_ONE,
        ShipType.TWO_BY_ONE, ShipType.TWO_BY_ONE, ShipType.TWO_BY_ONE,
        ShipType.ONE_BY_ONE, ShipType.ONE_BY_ONE,
        ShipType.ONE_BY_ONE, ShipType.ONE_BY_ONE
    };

    private final Board computerBoard;
    private final Map<Weapon.Kind, Integer> remainingWeapons;
    private int steps;

    public Computer() {
        computerBoard = new Board();
        remainingWeapons = new EnumMap<>(Weapon.Kind.class);

        // Each special weapon has one use per game.
        for (Weapon.Kind kind : Weapon.Kind.values()) {
            remainingWeapons.put(kind, 1);
        }

        steps = 0;
        placeShips();
    }

    public int getSteps() {
        return steps;
    }

    public int getRemainingWeapons(Weapon.Kind kind) {
        if (kind == null) {
            throw new IllegalArgumentException("Weapon kind is required.");
        }
        return remainingWeapons.get(kind);
    }

    public int getTotalShips() {
        return FLEET.length;
    }

    // Awards an additional use of the specified weapon.
    public void addWeaponUse(Weapon.Kind kind) {
        remainingWeapons.put(kind, getRemainingWeapons(kind) + 1);
    }

    // Counts unhit ship cells without revealing their coordinates.
    // The session validates and consumes the Sonar power-up.
    public int scanSonar(int row, int col) {
        int n = Board.getBoardSize();

        if (row < 0 || col < 0 || row > n - 3 || col > n - 3) {
            throw new game.board.OutOfBoundsException(
                "Sonar area must fit inside the board."
            );
        }

        int count = 0;

        for (int r = row; r < row + 3; r++) {
            for (int c = col; c < col + 3; c++) {
                if (computerBoard.getCell(r, c).getStatus()
                    == CellStatus.SHIP) {
                    count++;
                }
            }
        }
        return count;
    }

    public char[][] getVisibleBoard() {
        return computerBoard.getVisibleBoard();
    }

    public void printHiddenBoard() {
        System.out.println("Computer's Board (Hidden):");
        computerBoard.display(false);
    }

    public boolean allShipsDestroyed() {
        return computerBoard.allShipsDestroyed();
    }

    // Preserves the original fleet: 1x4, 2x3, 3x2, 4x1.
    private void placeShips() {
        if (!placeFleet(FLEET, 0)) {
            throw new InvalidPlacementException("Could not place all ships.");
        }
    }

    // Randomized backtracking.
    private boolean placeFleet(ShipType[] fleet, int index) {
        if (index == fleet.length) {
            return true;
        }

        int n = Board.getBoardSize();
        int size = fleet[index].getSize();
        List<int[]> positions = new ArrayList<>();

        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                for (int direction = 0;
                     direction < (size == 1 ? 1 : 2); direction++) {

                    ShipOrientation orientation = direction == 0
                        ? ShipOrientation.HORIZONTAL
                        : ShipOrientation.VERTICAL;

                    if (canPlaceShip(row, col, size, orientation)) {
                        positions.add(new int[]{row, col, direction});
                    }
                }
            }
        }

        Collections.shuffle(positions);

        for (int[] position : positions) {
            int row = position[0];
            int col = position[1];
            ShipOrientation orientation = position[2] == 0
                ? ShipOrientation.HORIZONTAL
                : ShipOrientation.VERTICAL;

            setShipCells(row, col, size, orientation, CellStatus.SHIP);

            if (placeFleet(fleet, index + 1)) {
                return true;
            }

            setShipCells(row, col, size, orientation, CellStatus.EMPTY);
        }

        return false;
    }

    private boolean canPlaceShip(
        int row, int col, int size, ShipOrientation orientation
    ) {
        boolean horizontal = orientation == ShipOrientation.HORIZONTAL;

        for (int i = 0; i < size; i++) {
            int r = row + (horizontal ? 0 : i);
            int c = col + (horizontal ? i : 0);

            if (!computerBoard.isInBounds(r, c)) {
                return false;
            }

            // Check surrounding cells, including diagonals.
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nr = r + dr;
                    int nc = c + dc;

                    if (computerBoard.isInBounds(nr, nc) &&
                        computerBoard.getCell(nr, nc).getStatus()
                            == CellStatus.SHIP) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private void setShipCells(
        int row, int col, int size, ShipOrientation orientation,
        CellStatus status
    ) {
        boolean horizontal = orientation == ShipOrientation.HORIZONTAL;

        for (int i = 0; i < size; i++) {
            int r = row + (horizontal ? 0 : i);
            int c = col + (horizontal ? i : 0);

            computerBoard.getCell(r, c).setStatus(status);
        }
    }

    // Backward-compatible methods returning only the result enum.
    public ShotResult takeShot(int row, int col) {
        return takeShotReport(row, col).getResult();
    }

    public ShotResult fireWeapon(Weapon weapon, int row, int col) {
        return fireWeaponReport(weapon, row, col).getResult();
    }

    // Detailed attack reports for scoring and bonuses.
    public AttackReport takeShotReport(int row, int col) {
        return attack(row, col, 1, 1, null);
    }

    // Special attack: coordinate is the upper-left corner.
    // A horizontal line starts in column 0; a vertical line in row 0.
    public AttackReport fireWeaponReport(Weapon weapon, int row, int col) {
        if (weapon == null) {
            return AttackReport.rejected(ShotResult.INVALID_WEAPON);
        }

        return attack(
            row, col, weapon.getRows(), weapon.getColumns(),
            weapon.getKind()
        );
    }

    // Shared path for ordinary and special attacks.
    private AttackReport attack(
        int row, int col, int height, int width, Weapon.Kind kind
    ) {
        if (allShipsDestroyed()) {
            return AttackReport.rejected(ShotResult.GAME_OVER);
        }

        int n = Board.getBoardSize();

        if (row < 0 || col < 0 || height < 1 || width < 1 ||
            height > n || width > n ||
            row > n - height || col > n - width) {
            return AttackReport.rejected(ShotResult.INVALID_COORDINATES);
        }

        if (kind != null && getRemainingWeapons(kind) == 0) {
            return AttackReport.rejected(ShotResult.WEAPON_UNAVAILABLE);
        }

        int missedCells = 0;
        List<int[]> newlyHit = new ArrayList<>();

        // Resolve the entire area before revealing water around sunk ships.
        for (int r = row; r < row + height; r++) {
            for (int c = col; c < col + width; c++) {
                Cell cell = computerBoard.getCell(r, c);

                if (cell.isShot()) {
                    continue;
                }

                if (cell.getStatus() == CellStatus.SHIP) {
                    cell.setStatus(CellStatus.HIT);
                    newlyHit.add(new int[]{r, c});
                } else {
                    cell.setStatus(CellStatus.MISS);
                    missedCells++;
                }
            }
        }

        if (newlyHit.isEmpty() && missedCells == 0) {
            return AttackReport.rejected(ShotResult.ALREADY_SHOT);
        }

        steps++;

        if (kind != null) {
            remainingWeapons.put(kind, getRemainingWeapons(kind) - 1);
        }

        List<Integer> destroyedShipSizes = new ArrayList<>();
        boolean[][] checked = new boolean[n][n];

        for (int[] hit : newlyHit) {
            if (checked[hit[0]][hit[1]]) {
                continue;
            }

            List<int[]> ship = getShipCells(hit[0], hit[1]);

            // Count a ship only once even if several of its cells
            // are hit by the same special attack.
            for (int[] position : ship) {
                checked[position[0]][position[1]] = true;
            }

            if (isShipFullyHit(ship)) {
                markSurroundingCells(ship);
                destroyedShipSizes.add(ship.size());
            }
        }

        return AttackReport.accepted(
            newlyHit.size(), missedCells, destroyedShipSizes
        );
    }

    // BFS collects the entire connected ship, including unhit cells.
    private List<int[]> getShipCells(int row, int col) {
        int n = Board.getBoardSize();
        boolean[][] visited = new boolean[n][n];
        List<int[]> ship = new ArrayList<>();

        ship.add(new int[]{row, col});
        visited[row][col] = true;

        int[][] directions = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1}
        };

        for (int i = 0; i < ship.size(); i++) {
            int[] position = ship.get(i);

            for (int[] d : directions) {
                int nr = position[0] + d[0];
                int nc = position[1] + d[1];

                if (!computerBoard.isInBounds(nr, nc) ||
                    visited[nr][nc]) {
                    continue;
                }

                CellStatus status =
                    computerBoard.getCell(nr, nc).getStatus();

                if (status == CellStatus.SHIP ||
                    status == CellStatus.HIT) {
                    visited[nr][nc] = true;
                    ship.add(new int[]{nr, nc});
                }
            }
        }

        return ship;
    }

    private boolean isShipFullyHit(List<int[]> ship) {
        for (int[] position : ship) {
            if (computerBoard.getCell(position[0], position[1])
                .getStatus() != CellStatus.HIT) {
                return false;
            }
        }

        return true;
    }

    // Reveal every empty neighbor of a fully destroyed ship.
    private void markSurroundingCells(List<int[]> ship) {
        for (int[] position : ship) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nr = position[0] + dr;
                    int nc = position[1] + dc;

                    if (computerBoard.isInBounds(nr, nc)) {
                        Cell cell = computerBoard.getCell(nr, nc);

                        if (cell.getStatus() == CellStatus.EMPTY) {
                            cell.setStatus(CellStatus.MISS);
                        }
                    }
                }
            }
        }
    }
}
