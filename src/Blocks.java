package com.butterflugel.gamepack;

final class Blocks extends Game {
    private static final int[][][] SHAPES = {
            {{0, 0}}, {{0, 0}, {1, 0}}, {{0, 0}, {0, 1}}, {{0, 0}, {1, 0}, {2, 0}}, {{0, 0}, {0, 1}, {0, 2}},
            {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, {{0, 0}, {0, 1}, {1, 1}}, {{1, 0}, {0, 1}, {1, 1}},
            {{0, 0}, {1, 0}, {2, 0}, {3, 0}}, {{0, 0}, {0, 1}, {0, 2}, {0, 3}}, {{0, 0}, {1, 0}, {2, 0}, {1, 1}},
            {{0, 0}, {0, 1}, {0, 2}, {1, 2}}, {{1, 0}, {2, 0}, {0, 1}, {1, 1}}, {{0, 0}, {1, 0}, {1, 1}, {2, 1}},
            {{0, 0}, {1, 0}, {2, 0}, {3, 0}, {4, 0}},
            {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {1, 1}, {2, 1}, {0, 2}, {1, 2}, {2, 2}}};
    int n, points;
    int[] board;
    int[] tray = {-1, -1, -1};
    private transient int chosen = -1, ghost = -1, advised = -1;
    private transient boolean pressed, dragging;
    private transient float fingerX, fingerY;
    private transient int[] burst;

    void reset() {
        chosen = ghost = advised = -1;
        pressed = dragging = false;
    }

    void start() {
        n = 8 + level;
        board = new int[n * n];
        deal();
    }

    private void deal() {
        int range = new int[]{10, 14, SHAPES.length}[level];
        for (int i = 0; i < 3; i++) tray[i] = random.nextInt(range);
    }

    boolean endless() { return true; }

    boolean hintable() { return true; }

    boolean hint() {
        for (int slot = 0; slot < 3; slot++) {
            if (tray[slot] < 0) continue;
            for (int i = 0; i < n * n; i++) {
                if (!fits(tray[slot], i)) continue;
                chosen = slot;
                advised = i;
                return true;
            }
        }
        return false;
    }

    private boolean fits(int shape, int at) {
        for (int[] c : SHAPES[shape]) {
            int x = at % n + c[0], y = at / n + c[1];
            if (x >= n || y >= n || board[y * n + x] != 0) return false;
        }
        return true;
    }

    private boolean stuck() {
        for (int shape : tray) {
            if (shape < 0) continue;
            for (int i = 0; i < n * n; i++) if (fits(shape, i)) return false;
        }
        return true;
    }

    private void place(int slot, int at) {
        int shape = tray[slot];
        if (over || shape < 0 || at < 0 || !fits(shape, at)) return;
        for (int[] c : SHAPES[shape]) board[at + c[1] * n + c[0]] = shape % 10 + 1;
        points += SHAPES[shape].length;
        boolean[] gone = new boolean[n * n];
        for (int k = 0; k < n; k++) {
            boolean row = true, col = true;
            for (int i = 0; i < n; i++) {
                row &= board[k * n + i] != 0;
                col &= board[i * n + k] != 0;
            }
            for (int i = 0; i < n; i++) {
                if (row) gone[k * n + i] = true;
                if (col) gone[i * n + k] = true;
            }
            if (row) points += 12;
            if (col) points += 12;
        }
        int[] cleared = new int[n * n];
        boolean any = false;
        for (int i = 0; i < n * n; i++) {
            if (!gone[i]) continue;
            cleared[i] = board[i];
            board[i] = 0;
            any = true;
        }
        if (any) {
            burst = cleared;
            animate(350);
        }
        tray[slot] = -1;
        advised = -1;
        chosen = -1;
        if (tray[0] < 0 && tray[1] < 0 && tray[2] < 0) deal();
        if (stuck()) over = true;
    }

    private Grid grid(float w, float h) { return new Grid(w, h * .72f, n, n); }

    private int slot(float x, float w) { return Math.max(0, Math.min(2, (int) (x / (w / 3)))); }

    private float wide(int shape, int axis) {
        int most = 0;
        for (int[] c : SHAPES[shape]) most = Math.max(most, c[axis] + 1);
        return most;
    }

    private float[] corner(Grid g) {
        return new float[]{fingerX - wide(tray[chosen], 0) * g.cell / 2, fingerY - (wide(tray[chosen], 1) + 1.2f) * g.cell};
    }

    private int snap(Grid g) {
        float[] c = corner(g);
        int col = Math.round((c[0] - g.left) / g.cell), row = Math.round((c[1] - g.top) / g.cell);
        return col < 0 || row < 0 || col >= n || row >= n || !fits(tray[chosen], row * n + col) ? -1 : row * n + col;
    }

    void tap(float x, float y, float w, float h) {
        if (y > h * .72f) {
            int slot = slot(x, w);
            chosen = tray[slot] < 0 || chosen == slot ? -1 : slot;
            return;
        }
        int at = grid(w, h).at(x, y);
        if (at < 0) chosen = -1;
        else if (chosen >= 0) place(chosen, at);
    }

    void move(float x, float y, float w, float h) {
        if (over) return;
        if (!pressed) {
            pressed = true;
            if (y > h * .72f) {
                int slot = slot(x, w);
                if (tray[slot] >= 0) {
                    chosen = slot;
                    dragging = true;
                }
            } else dragging = chosen >= 0;
        }
        if (!dragging) return;
        fingerX = x;
        fingerY = y;
        ghost = snap(grid(w, h));
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (dragging && ghost >= 0) place(chosen, ghost);
    }

    void release() {
        pressed = dragging = false;
        ghost = -1;
    }

    int score() { return points; }

    String status() { return over ? "No room left · Score " + points : "Score " + points; }

    String help() { return "Drag a piece from the bottom onto the board; it floats above your finger. You can also tap a piece and then a square. Full rows and columns clear."; }

    private void piece(Pen p, int shape, float x, float y, float s, int color) {
        for (int[] c : SHAPES[shape]) p.rect(x + c[0] * s + 1, y + c[1] * s + 1, s - 2, s - 2, s * .18f, color);
    }

    void draw(Pen p, float w, float h) {
        Grid g = grid(w, h);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) {
            p.rect(g.x(i % n) + 1, g.y(i / n) + 1, s - 2, s - 2, s * .18f, board[i] == 0 ? p.surface() : PALETTE[board[i] - 1]);
        }
        if (t < 1 && burst != null) {
            for (int i = 0; i < n * n; i++) {
                if (burst[i] == 0) continue;
                float side = (s - 2) * (1 - ease());
                p.rect(g.x(i % n) + (s - side) / 2, g.y(i / n) + (s - side) / 2, side, side, side * .3f, PALETTE[burst[i] - 1]);
            }
        }
        if (advised >= 0 && chosen >= 0 && !dragging) piece(p, tray[chosen], g.x(advised % n), g.y(advised / n), s, 0x99F08C00);
        if (dragging && ghost >= 0) piece(p, tray[chosen], g.x(ghost % n), g.y(ghost / n), s, (PALETTE[tray[chosen] % 10] & 0x00FFFFFF) | 0x70000000);
        for (int i = 0; i < 3; i++) {
            if (i == chosen && !dragging) p.frame(i * w / 3 + 4, h * .74f, w / 3 - 8, h * .25f, 16, 3, p.accent());
            if (tray[i] < 0 || dragging && i == chosen) continue;
            float unit = Math.min(w / 17, h * .045f);
            piece(p, tray[i], (i + .5f) * w / 3 - wide(tray[i], 0) * unit / 2, h * .865f - wide(tray[i], 1) * unit / 2, unit, PALETTE[tray[i] % 10]);
        }
        if (dragging) {
            float[] c = corner(g);
            piece(p, tray[chosen], c[0], c[1], s, PALETTE[tray[chosen] % 10]);
        }
    }
}
