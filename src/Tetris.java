package com.butterflugel.gamepack;

final class Tetris extends Game {
    private static final int[][] SHAPES = {{4, 5, 6, 7}, {5, 6, 9, 10}, {4, 5, 6, 9}, {5, 6, 8, 9}, {4, 5, 9, 10}, {4, 5, 6, 8}, {4, 5, 6, 10}};
    final int[] board = new int[200];
    int[] piece;
    int kind, next, px, py, points, lines;
    private transient int[] before;

    void start() {
        next = random.nextInt(7);
        for (int r = 20 - level * 2; r < 20; r++) {
            int hole = random.nextInt(10);
            for (int c = 0; c < 10; c++) if (c != hole) board[r * 10 + c] = 1 + random.nextInt(7);
        }
        spawn();
    }

    private int goal() { return new int[]{8, 12, 16}[level]; }

    private void spawn() {
        kind = next;
        next = random.nextInt(7);
        piece = SHAPES[kind].clone();
        px = 3;
        py = -1;
        if (!fits(piece, px, py)) over = true;
    }

    private boolean fits(int[] shape, int x, int y) {
        for (int v : shape) {
            int c = x + v % 4, r = y + v / 4;
            if (c < 0 || c > 9 || r > 19 || r >= 0 && board[r * 10 + c] != 0) return false;
        }
        return true;
    }

    private boolean shift(int dx, int dy) {
        if (!fits(piece, px + dx, py + dy)) return false;
        px += dx;
        py += dy;
        return true;
    }

    private void rotate() {
        if (kind == 1) return;
        int size = kind == 0 ? 4 : 3;
        int[] turned = new int[4];
        for (int i = 0; i < 4; i++) turned[i] = (piece[i] % 4) * 4 + size - 1 - piece[i] / 4;
        for (int kick : new int[]{0, -1, 1, -2, 2}) {
            if (fits(turned, px + kick, py)) {
                piece = turned;
                px += kick;
                return;
            }
        }
    }

    private void lock() {
        for (int v : piece) {
            int r = py + v / 4;
            if (r < 0) {
                over = true;
                return;
            }
            board[r * 10 + px + v % 4] = kind + 1;
        }
        int[] filled = board.clone();
        int cleared = 0;
        for (int r = 19; r >= 0; r--) {
            boolean full = true;
            for (int c = 0; c < 10; c++) full &= board[r * 10 + c] != 0;
            if (!full) continue;
            System.arraycopy(board, 0, board, 10, r * 10);
            java.util.Arrays.fill(board, 0, 10, 0);
            cleared++;
            r++;
        }
        lines += cleared;
        if (cleared > 0) {
            before = filled;
            animate(280);
        }
        points += new int[]{0, 100, 300, 500, 800}[cleared];
        if (lines >= goal()) win();
        else spawn();
    }

    int tickMillis() { return Math.max(100, -(stage - 1) * 20 + new int[]{700, 450, 280}[level] - lines * 8); }

    void tick() {
        if (!over && !shift(0, 1)) lock();
    }

    String[] actions() { return new String[]{"Left", "Rotate", "Right", "Drop"}; }

    String[] icons() { return new String[]{"left", "rotateRight", "right", "drop"}; }

    boolean realtime() { return true; }

    void carry(Game previous) { points = ((Tetris) previous).points; }

    void action(int a) {
        if (over) return;
        if (a == 0) shift(-1, 0);
        if (a == 1) rotate();
        if (a == 2) shift(1, 0);
        if (a == 3) {
            while (shift(0, 1)) points += 2;
            lock();
        }
    }

    void tap(float x, float y, float w, float h) { action(1); }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        float dx = x2 - x1, dy = y2 - y1;
        if (Math.abs(dx) > Math.abs(dy)) action(dx > 0 ? 2 : 0);
        else if (dy > 0) action(3);
    }

    boolean undoable() { return false; }

    int score() { return points; }

    String status() { return (won ? "Level clear! " : over ? "Game over · " : "") + "Score " + points + " · Lines " + lines + " / " + goal(); }

    String help() { return "Move and rotate the falling pieces to complete full rows. Tap the board to rotate, swipe sideways to move and swipe down to drop."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, 10, 20);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * 10, s * 20, 0, p.surface());
        boolean clearing = t < 1 && before != null;
        int[] shownBoard = clearing ? before : board;
        for (int r = 0; r < 20; r++) {
            boolean full = clearing;
            for (int c = 0; c < 10; c++) full &= shownBoard[r * 10 + c] != 0;
            for (int c = 0; c < 10; c++) {
                int v = shownBoard[r * 10 + c];
                if (v == 0) continue;
                float side = full ? s * (1 - ease()) : s;
                if (side > 2) block(p, g.x(c) + (s - side) / 2, g.y(r) + (s - side) / 2, side, v - 1);
                if (full && t < .35f) p.rect(g.x(c), g.y(r), s, s, 0, 0x99FFFFFF);
            }
        }
        if (!over && !clearing) {
            for (int v : piece) if (py + v / 4 >= 0) block(p, g.x(px + v % 4), g.y(py + v / 4), s, kind);
        }
    }

    private void block(Pen p, float x, float y, float s, int color) {
        p.rect(x + 1, y + 1, s - 2, s - 2, s * .15f, PALETTE[color]);
    }
}
