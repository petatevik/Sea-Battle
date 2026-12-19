import game.board.Board;
import game.player.AttackReport;
import game.session.BonusManager;
import game.session.Difficulty;
import game.session.GameManager;
import game.session.GameStatus;
import game.player.ShotResult;
import game.powerup.PowerUp;
import game.powerup.PowerUpResult;
import game.powerup.SonarReport;
import game.ship.ShipOrientation;
import game.weapon.Weapon;
import game.weapon.Weapon1x8;
import game.weapon.Weapon2x2;
import game.weapon.Weapon3x3;

import java.util.Locale;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Welcome to Sea Battle!");

            Difficulty difficulty = chooseDifficulty(scanner);

            if (difficulty == null) {
                return;
            }

            GameManager game = new GameManager(difficulty);
            System.out.println("Normal shot: A1");
            System.out.println("Row weapon: ROW B1");
            System.out.println("Column weapon: COL A3");
            System.out.println("Square weapons: 2X2 C3 or 3X3 C3");
            System.out.println("For square weapons, select the upper-left cell.");
            System.out.println("Each special weapon starts with one use.");
            System.out.println("Bonuses: 3 ships +3 steps; 5 ships +1 Weapon Reload;");
            System.out.println("3 consecutive ordinary hits earn Sonar.");
            System.out.println("Destroy the four-cell ship to earn Free Shot.");
            System.out.println("Use power-ups: SONAR C3, FREE A1, RELOAD LINE/2X2/3X3.");
            System.out.println("7 ships +3 steps; 9 ships +1 3x3.");
            System.out.println("Score: +10/hit, -2/miss, +50/ship, +5/unused step on victory.");
            System.out.println("Enter Q to quit.");

            while (game.getStatus() == GameStatus.IN_PROGRESS) {
                printBoard(game);
                printWeapons(game);
                printPowerUps(game);
                printProgress(game);
                System.out.print("Your turn: ");

                if (!scanner.hasNextLine()) {
                    return;
                }

                String input = scanner.nextLine().trim()
                    .toUpperCase(Locale.ROOT);

                if (input.equals("Q") || input.equals("QUIT")) {
                    return;
                }

                String[] parts = input.split("\\s+");
                AttackReport report;

                if (parts.length == 1) {
                    int[] coordinate = parseCoordinates(parts[0]);

                    if (coordinate == null) {
                        System.out.println("Invalid coordinates. Use A1 to H8.");
                        continue;
                    }

                    report = game.takeShot(
                        coordinate[0], coordinate[1]
                    );

                } else if (parts.length == 2) {
                    String command = parts[0];

                    if (command.equals("RELOAD")) {
                        Weapon.Kind kind = parseWeaponKind(parts[1]);
                        printPowerUpResult(
                            game.useWeaponReload(kind),
                            "Weapon reloaded."
                        );
                        continue;
                    }

                    int[] coordinate = parseCoordinates(parts[1]);

                    if (coordinate == null) {
                        System.out.println("Invalid coordinates.");
                        continue;
                    }

                    if (command.equals("SONAR")) {
                        SonarReport scan = game.useSonar(
                            coordinate[0], coordinate[1]
                        );

                        printPowerUpResult(
                            scan.getResult(),
                            scan.isSuccessful()
                                ? "Sonar: " + scan.getDetectedCells()
                                    + " unhit ship cells in this area."
                                : ""
                        );

                        continue;
                    }

                    if (command.equals("FREE")) {
                        report = game.useFreeShot(
                            coordinate[0], coordinate[1]
                        );
                    } else {
                        Weapon weapon = parseWeapon(command);

                        if (weapon == null) {
                            System.out.println("Unknown command.");
                            continue;
                        }

                        report = game.fireWeapon(
                            weapon, coordinate[0], coordinate[1]
                        );
                    }

                } else {
                    System.out.println("Invalid command. Try again.");
                    continue;
                }

                printResult(report.getResult());

                if (report.isAccepted()) {
                    System.out.println(
                        "Hits: " + report.getHitCells() +
                        " | Misses: " + report.getMissedCells() +
                        " | Ships sunk: " + report.getDestroyedShips()
                    );
                }

                for (BonusManager.Bonus bonus : game.getLastBonuses()) {
                    System.out.println("BONUS UNLOCKED: " + bonus.getDescription());
                }

                for (PowerUp powerUp : game.getLastPowerUpsEarned()) {
                    // Reload is already shown as the five-ship milestone.
                    if (powerUp != PowerUp.WEAPON_RELOAD) {
                        System.out.println(
                            "POWER-UP UNLOCKED: " + powerUp.getDisplayName()
                        );
                    }
                }
            }

            printBoard(game);

            if (game.getStatus() == GameStatus.WON) {
                System.out.println("Congratulations! You destroyed all ships!");
            } else {
                System.out.println("Game over! You ran out of steps.");
            }

            printProgress(game);
        }
    }

    private static Difficulty chooseDifficulty(Scanner scanner) {
        while (true) {
            System.out.print(
                "Choose difficulty: 1 Easy (45), 2 Medium (35), " +
                "3 Hard (28) [default 2]: "
            );

            if (!scanner.hasNextLine()) {
                return null;
            }

            String input = scanner.nextLine().trim().toUpperCase(Locale.ROOT);

            switch (input) {
                case "1":
                case "EASY":
                    return Difficulty.EASY;
                case "":
                case "2":
                case "MEDIUM":
                    return Difficulty.MEDIUM;
                case "3":
                case "HARD":
                    return Difficulty.HARD;
                case "Q":
                case "QUIT":
                    return null;
                default:
                    System.out.println("Please choose 1, 2 or 3.");
            }
        }
    }

    private static void printProgress(GameManager game) {
        System.out.println(
            "Difficulty: " + game.getDifficulty() +
            " | Steps left: " + game.getRemainingSteps() +
            " | Steps used: " + game.getStepsUsed()
        );

        System.out.println(
            "Ships destroyed: " + game.getShipsDestroyed() +
            "/" + game.getTotalShips() +
            " | Score: " + game.getScore()
        );

        System.out.println(
            "Consecutive ordinary hits: " + game.getOrdinaryHitStreak() +
            "/3 | Free shots used: " + game.getFreeShotsUsed()
        );

        BonusManager.Bonus next = game.getNextBonus();

        if (next != null && game.getStatus() == GameStatus.IN_PROGRESS) {
            System.out.println(
                "Next bonus: " + next.getDescription() +
                " at " + next.getMilestone() + " ships"
            );
        }
    }

    private static int[] parseCoordinates(String input) {
        int n = Board.getBoardSize();

        if (!input.matches("[A-Z][1-9][0-9]*")) {
            return null;
        }

        int row = input.charAt(0) - 'A';

        try {
            int col = Integer.parseInt(input.substring(1)) - 1;

            if (row < 0 || row >= n || col < 0 || col >= n) {
                return null;
            }

            return new int[]{row, col};

        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Weapon parseWeapon(String command) {
        switch (command) {
            case "ROW":
                return new Weapon1x8(ShipOrientation.HORIZONTAL);
            case "COL":
                return new Weapon1x8(ShipOrientation.VERTICAL);
            case "2X2":
                return new Weapon2x2();
            case "3X3":
                return new Weapon3x3();
            default:
                return null;
        }
    }

    private static Weapon.Kind parseWeaponKind(String name) {
        switch (name) {
            case "LINE":
            case "ROW":
            case "COL":
                return Weapon.Kind.LINE;
            case "2X2":
                return Weapon.Kind.SQUARE_2;
            case "3X3":
                return Weapon.Kind.SQUARE_3;
            default:
                return null;
        }
    }

    private static void printBoard(GameManager game) {
        char[][] board = game.getVisibleBoard();

        System.out.print("  ");

        for (int col = 0; col < board.length; col++) {
            System.out.print((col + 1) + " ");
        }

        System.out.println();

        for (int row = 0; row < board.length; row++) {
            System.out.print((char) ('A' + row) + " ");

            for (char symbol : board[row]) {
                System.out.print(symbol + " ");
            }

            System.out.println();
        }
    }

    private static void printWeapons(GameManager game) {
        System.out.println(
            "Weapons remaining: Line " +
            game.getRemainingWeapons(Weapon.Kind.LINE) +
            " | 2x2 " +
            game.getRemainingWeapons(Weapon.Kind.SQUARE_2) +
            " | 3x3 " +
            game.getRemainingWeapons(Weapon.Kind.SQUARE_3)
        );
    }

    private static void printPowerUps(GameManager game) {
        System.out.println(
            "Power-ups: Sonar " + game.getPowerUpCount(PowerUp.SONAR) +
            " | Free Shot " + game.getPowerUpCount(PowerUp.FREE_SHOT) +
            " | Reload " + game.getPowerUpCount(PowerUp.WEAPON_RELOAD)
        );
    }

    private static void printPowerUpResult(
        PowerUpResult result, String successMessage
    ) {
        switch (result) {
            case SUCCESS:
                System.out.println(successMessage);
                break;
            case UNAVAILABLE:
                System.out.println("You do not have this power-up.");
                break;
            case INVALID_COORDINATES:
                System.out.println("The sonar area extends outside the board.");
                break;
            case INVALID_WEAPON:
                System.out.println("Choose LINE, 2X2 or 3X3 to reload.");
                break;
            case GAME_OVER:
                System.out.println("The game is already over.");
                break;
        }
    }

    private static void printResult(ShotResult result) {
        switch (result) {
            case HIT:
                System.out.println("You hit a ship!");
                break;
            case MISS:
                System.out.println("You missed!");
                break;
            case SHIP_DESTROYED:
                System.out.println("You destroyed a ship!");
                break;
            case ALREADY_SHOT:
                System.out.println("All targeted cells are already revealed.");
                break;
            case INVALID_COORDINATES:
                System.out.println("The attack extends outside the board.");
                break;
            case WEAPON_UNAVAILABLE:
                System.out.println("You have no uses left for that weapon.");
                break;
            case POWER_UP_UNAVAILABLE:
                System.out.println("You do not have a Free Shot.");
                break;
            case INVALID_WEAPON:
                System.out.println("Invalid weapon.");
                break;
            case GAME_OVER:
                System.out.println("The game is already over.");
                break;
        }
    }
}
