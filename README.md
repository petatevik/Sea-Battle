![Sea Battle gameplay](docs/gameplay.png)

# Sea Battle

A Java desktop strategy game in which the player hunts a randomly deployed fleet on an 8 × 8 board within a limited number of moves. Built with Java Swing and object-oriented programming principles, the graphical interface integrates directly with the game engine.

**Technology stack:** Java 21 · Swing · object-oriented programming · backtracking · BFS

## Overview

### Features

- Randomized ship placement using backtracking, with mandatory separation between ships.
- Ship destruction detection using breadth-first search (BFS).
- Clickable battlefield with automatic revelation of water around destroyed ships.
- Three difficulty levels and a step-based challenge.
- Ordinary shots, entire row/column attacks, 2 × 2 and 3 × 3 area attacks.
- Earnable Sonar, Free Shot, and Weapon Reload power-ups.
- Live scoring, ship progress, ammunition, hit streaks, and a mission log.
- Victory and defeat conditions, new-game confirmation, and keyboard targeting.

## Approach

### Game mechanics

| Difficulty | Starting steps |
| --- | ---: |
| Easy | 45 |
| Medium | 35 |
| Hard | 28 |

The fleet contains one four-cell ship, two three-cell ships, three two-cell ships, and four single-cell ships.

| Milestone | Reward |
| --- | --- |
| 3 consecutive ordinary hits | Sonar scan |
| Destroy the four-cell ship | Free Shot |
| Destroy 3 ships | +3 steps |
| Destroy 5 ships | Weapon Reload |
| Destroy 7 ships | +3 steps |
| Destroy 9 ships | Extra 3 × 3 weapon |

Each valid paid attack spends one step, regardless of attack area. Invalid or repeated attacks are free. The player wins by destroying the entire fleet and loses when the step budget is exhausted, unless a step bonus is earned. Victory on the last step is valid.

**Scoring:** +10 per newly hit ship cell, −2 per newly attacked water cell, +50 per destroyed ship, and +5 per remaining step on victory. Automatically revealed cells do not affect the score.

### Architecture

The presentation layer communicates with `GameManager`, which coordinates game progression, score and rewards. The board engine uses randomized backtracking to generate valid layouts and BFS to identify connected ship cells. The UI renders only a filtered visible-board snapshot.

## Results

The project includes plain Java test suites, with no external testing framework required:

- `BackendTest` — validates 1,000 randomized boards and the attack engine.
- `game.session.GameSessionTest` — tests difficulty, bonuses, scoring, and win/loss rules.
- `game.session.PowerUpTest` — tests power-up rewards, inventory and consumption.
- `game.ui.DesktopUITest` — exercises Swing startup, controls, targeting, restart and end-game behavior in headless mode.

The test suites pass on JDK 21. The included screenshots were rendered from the actual Swing panels.

## Getting started

### Requirements

- Java Development Kit (JDK) 21
- IntelliJ IDEA, or any Java-compatible IDE

No third-party libraries or additional package managers are required.

### Run in IntelliJ IDEA

1. Clone the repository or download the source.
2. Open the project and configure JDK 21.
3. Mark `src` as a Sources Root and `tests` as a Test Sources Root if necessary.
4. Open `src/game/ui/SeaBattleGUI.java` and run its `main()` method.
5. Choose a difficulty to begin.

![Difficulty selection](docs/difficulty-selection.png)

The console version remains available by running `src/Main.java`.

### Run from the terminal

**Windows PowerShell**

```powershell
$files = Get-ChildItem -Path src -Recurse -Filter *.java
javac -encoding UTF-8 -d out $files.FullName
java -cp out game.ui.SeaBattleGUI
```

**macOS / Linux**

```bash
find src -name '*.java' -print0 | xargs -0 javac -encoding UTF-8 -d out
java -cp out game.ui.SeaBattleGUI
```

A desktop environment is required for the graphical version.

### Run the tests (Windows PowerShell)

```powershell
$files = Get-ChildItem -Path src,tests -Recurse -Filter *.java
javac -encoding UTF-8 -d out $files.FullName
java -cp out BackendTest
java -cp out game.session.GameSessionTest
java -cp out game.session.PowerUpTest
java -Djava.awt.headless=true -cp out game.ui.DesktopUITest
```

## Repository contents

```text
src/
├── Main.java
└── game/
    ├── board/     # Board, cells, statuses and validation
    ├── player/    # Randomized fleet and attack reports
    ├── powerup/   # Inventory and power-up results
    ├── session/   # Difficulty, scoring, bonuses and session state
    ├── ship/      # Ship types and orientations
    ├── ui/        # Swing presentation and difficulty selection
    └── weapon/    # Weapon geometry and types
tests/            # Backend and UI integration tests
docs/             # Interface previews
```
