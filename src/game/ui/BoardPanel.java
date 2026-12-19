package game.ui;

import game.board.Board;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.function.BiConsumer;

/** Draws only the filtered board returned by GameManager. */
final class BoardPanel extends JPanel {
    private final int n = Board.getBoardSize();
    private final BiConsumer<Integer, Integer> onTarget;
    private char[][] board;
    private AttackMode mode = AttackMode.STANDARD;
    private int hoveredRow = -1;
    private int hoveredCol = -1;
    private boolean playable = true;

    BoardPanel(BiConsumer<Integer, Integer> onTarget) {
        this.onTarget = onTarget;
        board = new char[n][n];
        for (char[] row : board) java.util.Arrays.fill(row, '~');

        setBackground(Theme.PANEL);
        setFocusable(true);
        setPreferredSize(new Dimension(490, 455));
        setMinimumSize(new Dimension(285, 285));
        setToolTipText("Choose a target. Arrow keys and Enter also work.");
        getAccessibleContext().setAccessibleName("Sea Battle targeting grid");
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent event) {
                updateHover(event.getX(), event.getY());
            }
            @Override public void mouseExited(MouseEvent event) {
                hoveredRow = -1;
                hoveredCol = -1;
                repaint();
            }
            @Override public void mousePressed(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event)) return;
                requestFocusInWindow();
                updateHover(event.getX(), event.getY());
                activate();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        bind("UP", -1, 0);
        bind("DOWN", 1, 0);
        bind("LEFT", 0, -1);
        bind("RIGHT", 0, 1);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "activate");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("SPACE"), "activate");
        getActionMap().put("activate", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { activate(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) {
                if (hoveredRow < 0) { hoveredRow = 0; hoveredCol = 0; }
                repaint();
            }
            @Override public void focusLost(FocusEvent event) { repaint(); }
        });
    }

    private void bind(String key, int dr, int dc) {
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (!playable) return;
                hoveredRow = Math.max(0, Math.min(n - 1, Math.max(0, hoveredRow) + dr));
                hoveredCol = Math.max(0, Math.min(n - 1, Math.max(0, hoveredCol) + dc));
                repaint();
            }
        });
    }

    void setState(char[][] snapshot, AttackMode mode, boolean playable) {
        this.board = snapshot;
        this.mode = mode;
        this.playable = playable;
        setCursor(Cursor.getPredefinedCursor(
            playable ? Cursor.CROSSHAIR_CURSOR : Cursor.DEFAULT_CURSOR
        ));
        repaint();
    }

    private int cellSize() {
        return Math.max(1, Math.min((getWidth() - 42) / n, (getHeight() - 34) / n));
    }

    private int originX() {
        return (getWidth() - n * cellSize()) / 2 + 10;
    }

    private int originY() {
        return (getHeight() - n * cellSize()) / 2 + 9;
    }

    Point cellCenter(int row, int col) {
        return new Point(originX() + col * cellSize() + cellSize()/2,
            originY() + row * cellSize() + cellSize()/2);
    }

    private void updateHover(int x, int y) {
        int size = cellSize();
        int dx = x - originX(), dy = y - originY();

        if (dx < 0 || dy < 0 || dx >= n * size || dy >= n * size) {
            hoveredRow = hoveredCol = -1;
        } else {
            hoveredCol = dx / size;
            hoveredRow = dy / size;
        }
        repaint();
    }

    private void activate() {
        if (playable && hoveredRow >= 0 && hoveredCol >= 0) {
            onTarget.accept(hoveredRow, hoveredCol);
        }
    }

    private boolean areaFits(int row, int col) {
        return row >= 0 && col >= 0 &&
            row + mode.rows <= n && col + mode.cols <= n;
    }

    private boolean hasUnknown(int row, int col) {
        if (!areaFits(row, col)) return false;
        if (mode == AttackMode.SONAR) return true;

        for (int r = row; r < row + mode.rows; r++) {
            for (int c = col; c < col + mode.cols; c++) {
                if (board[r][c] == '~') return true;
            }
        }
        return false;
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int size = cellSize(), x0 = originX(), y0 = originY();
            if (size < 6) return;
            int ar = mode.anchorRow(hoveredRow), ac = mode.anchorCol(hoveredCol);
            boolean hovering = playable && hoveredRow >= 0 && hoveredCol >= 0;
            boolean valid = hovering && areaFits(ar, ac) && hasUnknown(ar, ac);

            g.setFont(Theme.font(Font.BOLD, 12));
            g.setColor(Theme.MUTED);
            FontMetrics metrics = g.getFontMetrics();
            for (int c = 0; c < n; c++) {
                String label = String.valueOf(c + 1);
                g.drawString(label, x0 + c * size + (size - metrics.stringWidth(label))/2,
                    y0 - 9);
            }
            for (int r = 0; r < n; r++) {
                String label = String.valueOf((char)('A' + r));
                g.drawString(label, x0 - 20, y0 + r * size + size/2 + metrics.getAscent()/2 - 2);
            }

            int inset = Math.max(2, size / 20);
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    int x = x0 + c * size + inset;
                    int y = y0 + r * size + inset;
                    int w = size - 2 * inset;
                    char status = board[r][c];
                    boolean target = hovering &&
                        r >= ar && r < ar + mode.rows &&
                        c >= ac && c < ac + mode.cols;

                    Color base = status == 'X' ? new Color(91, 50, 55)
                        : status == 'O' ? new Color(17, 42, 56)
                        : new Color(22, 58, 73);
                    Color edge = status == 'X' ? Theme.HIT
                        : status == 'O' ? new Color(37, 72, 89)
                        : new Color(42, 88, 103);

                    g.setColor(base);
                    g.fillRoundRect(x, y, w, w, 8, 8);

                    if (target) {
                        Color highlight = !valid ? Theme.HIT
                            : mode == AttackMode.SONAR ? Theme.GOLD : Theme.ACCENT;
                        g.setColor(new Color(highlight.getRed(), highlight.getGreen(), highlight.getBlue(), 50));
                        g.fillRoundRect(x, y, w, w, 8, 8);
                        edge = highlight;
                    }

                    g.setColor(edge);
                    g.setStroke(new BasicStroke(target ? 2f : 1f));
                    g.drawRoundRect(x, y, w-1, w-1, 8, 8);

                    int cx = x + w/2, cy = y + w/2;

                    if (status == 'X') {
                        int s = Math.max(5, w / 5);
                        g.setColor(Theme.HIT);
                        g.setStroke(new BasicStroke(Math.max(2f, w/14f),
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g.drawLine(cx-s, cy-s, cx+s, cy+s);
                        g.drawLine(cx+s, cy-s, cx-s, cy+s);
                    } else if (status == 'O') {
                        g.setColor(Theme.WATER);
                        int d = Math.max(4, w/8);
                        g.fillOval(cx-d/2, cy-d/2, d, d);
                    } else {
                        // Subtle sea/radar grid mark: not a hidden ship.
                        g.setColor(new Color(57, 100, 115));
                        g.drawLine(cx-3, cy, cx+3, cy);
                        g.drawLine(cx, cy-3, cx, cy+3);
                    }
                }
            }

            if (hovering && hasFocus()) {
                int x = x0 + hoveredCol * size + 1;
                int y = y0 + hoveredRow * size + 1;
                g.setColor(Theme.TEXT);
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new RoundRectangle2D.Float(x, y, size-2, size-2, 8, 8));
            }
        } finally {
            g.dispose();
        }
    }
}
