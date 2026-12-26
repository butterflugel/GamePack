package com.butterflugel.gamepack;

final class Blocks extends Game {
    private static final int[][][] SHAPES = {
            {{0, 0}}, {{0, 0}, {1, 0}}, {{0, 0}, {0, 1}}, {{0, 0}, {1, 0}, {2, 0}}, {{0, 0}, {0, 1}, {0, 2}},
            {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, {{0, 0}, {1, 0}, {2, 0}, {3, 0}}, {{0, 0}, {0, 1}, {0, 2}, {0, 3}},
            {{0, 0}, {0, 1}, {1, 1}}, {{1, 0}, {0, 1}, {1, 1}}, {{0, 0}, {1, 0}, {2, 0}, {1, 1}},
            {{0, 0}, {0, 1}, {0, 2}, {1, 2}}, {{1, 0}, {2, 0}, {0, 1}, {1, 1}}, {{0, 0}, {1, 0}, {1, 1}, {2, 1}},
            {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {1, 1}, {2, 1}, {0, 2}, {1, 2}, {2, 2}}};
    final int[] board = new int[64];
    int[] tray = {-1, -1, -1};
    int points;
    transient int chosen = -1, ghost = -1;
    private transient int[] burst;

    void reset() { chosen = ghost = -1; }

    void start() { deal(); }

    private void deal() {
        int range = level == 0 ? 10 : SHAPES.length;
        for (int i = 0; i < 3; i++) tray[i] = random.nextInt(range);
    }

    private int target() { return new int[]{150, 250, 400}[level] + Math.min(stage - 1, 20) * 20; }

    private boolean fits(int shape, int at) {
        for (int[] c : SHAPES[shape]) {
            int x = at % 8 + c[0], y = at / 8 + c[1];
            if (x > 7 || y > 7 || board[y * 8 + x] != 0) return false;
        }
        return true;
    }

    private boolean stuck() {
        for (int shape : tray) {
            if (shape < 0) continue;
            for (int i = 0; i < 64; i++) if (fits(shape, i)) return false;
        }
        return true;
    }

    private void place(int slot, int at) {
        int shape = tray[slot];
        if (over || shape < 0 || at < 0 || !fits(shape, at)) return;
        for (int[] c : SHAPES[shape]) board[at + c[1] * 8 + c[0]] = shape % PALETTE.length + 1;
        points += SHAPES[shape].length;
        boolean[] gone = new boolean[64];
        for (int k = 0; k < 8; k++) {
            boolean row = true, col = true;
            for (int i = 0; i < 8; i++) {
                row &= board[k * 8 + i] != 0;
                col &= board[i * 8 + k] != 0;
            }
            for (int i = 0; i < 8; i++) {
                if (row) gone[k * 8 + i] = true;
                if (col) gone[i * 8 + k] = true;
            }
            if (row) points += 10;
            if (col) points += 10;
        }
        int[] cleared = new int[64];
        boolean any = false;
        for (int i = 0; i < 64; i++) {
            if (!gone[i]) continue;
            cleared[i] = board[i];
            board[i] = 0;
            any = true;
        }
        if (any) {
            burst = cleared;
            animate(320);
        }
        tray[slot] = -1;
        chosen = -1;
        if (tray[0] < 0 && tray[1] < 0 && tray[2] < 0) deal();
        if (points >= target()) win();
        else if (stuck()) over = true;
    }

    private Grid grid(float w, float h) { return new Grid(w, h * .74f, 8, 8); }

    void tap(float x, float y, float w, float h) {
        if (y > h * .76f) {
            int slot = Math.min(2, (int) (x / (w / 3)));
            chosen = tray[slot] < 0 ? -1 : slot;
        } else if (chosen >= 0) place(chosen, grid(w, h).at(x, y));
    }

    private int under(float x, float y, float w, float h) {
        Grid g = grid(w, h);
        float wide = 0, tall = 0;
        for (int[] c : SHAPES[tray[chosen]]) {
            wide = Math.max(wide, c[0] + 1);
            tall = Math.max(tall, c[1] + 1);
        }
        return g.at(x - (wide - 1) * g.cell / 2, y - (tall + .5f) * g.cell);
    }

    void move(float x, float y, float w, float h) {
        if (y > h * .76f && ghost < 0) {
            int slot = Math.min(2, (int) (x / (w / 3)));
            if (tray[slot] >= 0) chosen = slot;
        }
        if (chosen >= 0) ghost = under(x, y, w, h);
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (chosen >= 0 && y1 > h * .76f) place(chosen, under(x2, y2, w, h));
    }

    void release() { ghost = -1; }

    int score() { return points; }

    String status() { return won ? "Target reached!" : over ? "No room left. Undo or start again" : "Score " + points + " / " + target(); }

    String help() { return "Drag a piece onto the board, or tap a piece and then a square. Full rows and columns clear. Reach the target score to finish the level."; }

    private void piece(Pen p, int shape, float x, float y, float s, int color) {
        for (int[] c : SHAPES[shape]) p.rect(x + c[0] * s + 1, y + c[1] * s + 1, s - 2, s - 2, s * .18f, color);
    }

    void draw(Pen p, float w, float h) {
        Grid g = grid(w, h);
        float s = g.cell;
        for (int i = 0; i < 64; i++) {
            p.rect(g.x(i % 8) + 1, g.y(i / 8) + 1, s - 2, s - 2, s * .18f, board[i] == 0 ? p.surface() : PALETTE[board[i] - 1]);
        }
        if (t < 1 && burst != null) {
            for (int i = 0; i < 64; i++) {
                if (burst[i] == 0) continue;
                float side = (s - 2) * (1 - ease());
                p.rect(g.x(i % 8) + (s - side) / 2, g.y(i / 8) + (s - side) / 2, side, side, side * .3f, PALETTE[burst[i] - 1]);
            }
        }
        if (chosen >= 0 && ghost >= 0 && fits(tray[chosen], ghost)) {
            piece(p, tray[chosen], g.x(ghost % 8), g.y(ghost / 8), s, (PALETTE[tray[chosen] % PALETTE.length] & 0x00FFFFFF) | 0x80000000);
        }
        for (int i = 0; i < 3; i++) {
            if (i == chosen) p.frame(i * w / 3 + 4, h * .76f, w / 3 - 8, h * .23f, 16, 3, p.accent());
            if (tray[i] < 0) continue;
            float unit = Math.min(w / 15, h * .05f), wide = 0, tall = 0;
            for (int[] c : SHAPES[tray[i]]) {
                wide = Math.max(wide, c[0] + 1);
                tall = Math.max(tall, c[1] + 1);
            }
            piece(p, tray[i], (i + .5f) * w / 3 - wide * unit / 2, h * .875f - tall * unit / 2, unit, PALETTE[tray[i] % PALETTE.length]);
        }
    }
}
