package com.butterflugel.gamepack;

final class Match extends Game {
    final int[] cells = new int[64];
    transient int selected = -1;
    int moves = 30, points;

    void reset() { selected = -1; }

    void start() { fill(); }

    private void fill() {
        do {
            for (int i = 0; i < 64; i++) {
                do cells[i] = random.nextInt(6);
                while (i % 8 > 1 && cells[i - 1] == cells[i] && cells[i - 2] == cells[i]
                        || i > 15 && cells[i - 8] == cells[i] && cells[i - 16] == cells[i]);
            }
        } while (!possible());
    }

    private boolean[] matches() {
        boolean[] hit = new boolean[64];
        for (int i = 0; i < 64; i++) {
            if (cells[i] < 0) continue;
            if (i % 8 < 6 && cells[i + 1] == cells[i] && cells[i + 2] == cells[i]) hit[i] = hit[i + 1] = hit[i + 2] = true;
            if (i < 48 && cells[i + 8] == cells[i] && cells[i + 16] == cells[i]) hit[i] = hit[i + 8] = hit[i + 16] = true;
        }
        return hit;
    }

    private boolean any(boolean[] a) {
        for (boolean b : a) if (b) return true;
        return false;
    }

    private void exchange(int a, int b) {
        int t = cells[a];
        cells[a] = cells[b];
        cells[b] = t;
    }

    private boolean works(int a, int b) {
        exchange(a, b);
        boolean ok = any(matches());
        exchange(a, b);
        return ok;
    }

    boolean possible() {
        for (int i = 0; i < 64; i++) {
            if (i % 8 < 7 && works(i, i + 1)) return true;
            if (i < 56 && works(i, i + 8)) return true;
        }
        return false;
    }

    private void trade(int a, int b) {
        if (over || Math.abs(a / 8 - b / 8) + Math.abs(a % 8 - b % 8) != 1 || !works(a, b)) return;
        exchange(a, b);
        moves--;
        int chain = 1;
        for (boolean[] hit = matches(); any(hit); hit = matches(), chain++) {
            for (int i = 0; i < 64; i++) {
                if (hit[i]) {
                    cells[i] = -1;
                    points += 10 * chain;
                }
            }
            for (int c = 0; c < 8; c++) {
                int to = 7;
                for (int r = 7; r >= 0; r--) if (cells[r * 8 + c] >= 0) cells[to-- * 8 + c] = cells[r * 8 + c];
                while (to >= 0) cells[to-- * 8 + c] = random.nextInt(6);
            }
        }
        if (points >= target()) win();
        else if (moves == 0) over = true;
        else if (!possible()) fill();
    }

    private int target() { return new int[]{1000, 1800, 2600}[level]; }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, 8, 8).at(x, y);
        if (at < 0) return;
        if (selected >= 0 && Math.abs(selected / 8 - at / 8) + Math.abs(selected % 8 - at % 8) == 1) {
            trade(selected, at);
            selected = -1;
        } else selected = at;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        Grid g = new Grid(w, h, 8, 8);
        int a = g.at(x1, y1);
        if (a < 0) return;
        float dx = x2 - x1, dy = y2 - y1;
        int c = a % 8, r = a / 8;
        if (Math.abs(dx) > Math.abs(dy)) c += dx > 0 ? 1 : -1;
        else r += dy > 0 ? 1 : -1;
        if (c >= 0 && c < 8 && r >= 0 && r < 8) trade(a, r * 8 + c);
        selected = -1;
    }

    int score() { return points; }

    String status() { return (won ? "You win! " : over ? "Out of moves. " : "") + "Score " + points + " / " + target() + " · Moves " + moves; }

    String help() { return "Swap two neighbors to line up three or more of a kind. Reach the target score before the moves run out. Chains score more."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, 8, 8);
        float s = g.cell, r = s * .34f;
        for (int i = 0; i < 64; i++) {
            float x = g.x(i % 8) + s / 2, y = g.y(i / 8) + s / 2;
            p.rect(x - s / 2 + 1, y - s / 2 + 1, s - 2, s - 2, s * .12f, i == selected ? p.line() : p.surface());
            Shapes.draw(p, cells[i], x, y, r);
        }
    }
}
