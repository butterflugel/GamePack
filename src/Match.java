package com.butterflugel.gamepack;

final class Match extends Game {
    final int[] cells = new int[64];
    transient int selected = -1, other = -1;
    transient java.util.ArrayList<int[][]> frames;
    int timeLeft, points;

    void reset() { selected = other = -1; }

    void start() {
        timeLeft = new int[]{60000, 50000, 40000}[level];
        fill();
    }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return 100; }

    void tick() {
        if (over) return;
        timeLeft = Math.max(0, timeLeft - 100);
        if (timeLeft == 0) over = true;
    }

    private int kinds() { return level == 0 ? 6 : 7; }

    private void fill() {
        do {
            for (int i = 0; i < 64; i++) cells[i] = -1;
            for (int i = 0; i < 64; i++) {
                do cells[i] = random.nextInt(kinds());
                while (matches()[i]);
            }
        } while (!possible());
    }

    boolean[] matches() {
        boolean[] hit = new boolean[64];
        for (int i = 0; i < 64; i++) {
            if (cells[i] < 0) continue;
            if (i % 8 < 6 && cells[i + 1] == cells[i] && cells[i + 2] == cells[i]) hit[i] = hit[i + 1] = hit[i + 2] = true;
            if (i < 48 && cells[i + 8] == cells[i] && cells[i + 16] == cells[i]) hit[i] = hit[i + 8] = hit[i + 16] = true;
            if (i % 8 < 7 && i < 56 && cells[i + 1] == cells[i] && cells[i + 8] == cells[i] && cells[i + 9] == cells[i]) {
                hit[i] = hit[i + 1] = hit[i + 8] = hit[i + 9] = true;
            }
        }
        return hit;
    }

    private boolean any(boolean[] a) {
        for (boolean b : a) if (b) return true;
        return false;
    }

    private void exchange(int a, int b) {
        int c = cells[a];
        cells[a] = cells[b];
        cells[b] = c;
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
        if (over || Math.abs(a / 8 - b / 8) + Math.abs(a % 8 - b % 8) != 1) return;
        other = -1;
        frames = new java.util.ArrayList<>();
        boolean good = works(a, b);
        exchange(a, b);
        int[][] swap = new int[4][64];
        swap[0] = cells.clone();
        swap[1][a] = b % 8 - a % 8;
        swap[2][a] = b / 8 - a / 8;
        swap[1][b] = -swap[1][a];
        swap[2][b] = -swap[2][a];
        frames.add(swap);
        if (!good) {
            exchange(a, b);
            int[][] back = {cells.clone(), swap[1], swap[2], new int[64]};
            frames.add(back);
            animate(300);
            return;
        }
        int chain = 1;
        for (boolean[] hit = matches(); any(hit); hit = matches(), chain++) {
            int[][] pop = new int[4][64], fall = new int[4][64];
            pop[0] = cells.clone();
            for (int i = 0; i < 64; i++) {
                if (hit[i]) {
                    pop[3][i] = 1;
                    cells[i] = -1;
                    points += 10 * chain;
                    timeLeft = Math.min(90000, timeLeft + Math.max(80, 320 - points / 15));
                }
            }
            for (int c = 0; c < 8; c++) {
                int to = 7;
                for (int r = 7; r >= 0; r--) {
                    if (cells[r * 8 + c] < 0) continue;
                    cells[to * 8 + c] = cells[r * 8 + c];
                    fall[2][to * 8 + c] = r - to;
                    to--;
                }
                for (int gap = to + 1; to >= 0; to--) {
                    cells[to * 8 + c] = random.nextInt(kinds());
                    fall[2][to * 8 + c] = -gap;
                }
            }
            fall[0] = cells.clone();
            frames.add(pop);
            frames.add(fall);
        }
        animate(170 * frames.size());
        if (!possible()) fill();
    }

    boolean endless() { return true; }

    boolean hintable() { return true; }

    boolean hint() {
        for (int i = 0; i < 64; i++) {
            for (int b : new int[]{i % 8 < 7 ? i + 1 : -1, i < 56 ? i + 8 : -1}) {
                if (b < 0 || !works(i, b)) continue;
                selected = i;
                other = b;
                return true;
            }
        }
        return false;
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h - 20, 8, 8).at(x, y);
        if (at < 0) selected = -1;
        if (over || at < 0 || t < 1) return;
        if (selected >= 0 && Math.abs(selected / 8 - at / 8) + Math.abs(selected % 8 - at % 8) == 1) {
            trade(selected, at);
            selected = -1;
        } else selected = at;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        int a = new Grid(w, h - 20, 8, 8).at(x1, y1);
        if (a < 0 || t < 1) return;
        float dx = x2 - x1, dy = y2 - y1;
        int c = a % 8, r = a / 8;
        if (Math.abs(dx) > Math.abs(dy)) c += dx > 0 ? 1 : -1;
        else r += dy > 0 ? 1 : -1;
        if (c >= 0 && c < 8 && r >= 0 && r < 8) trade(a, r * 8 + c);
        selected = -1;
    }

    int score() { return points; }

    String status() { return (over ? "Time is up. " : "") + "Score " + points + " · " + (timeLeft + 999) / 1000 + "s"; }

    String help() { return "Swap two neighbors to make a line of three or a 2×2 square. Score as much as you can before time runs out. Matches add time, but less as your score climbs. Chains score more."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h - 20, 8, 8);
        float s = g.cell, u = 0;
        int[][] frame = null;
        if (t < 1 && frames != null) {
            float at = t * frames.size();
            frame = frames.get(Math.min(frames.size() - 1, (int) at));
            u = at - (int) at;
        }
        for (int i = 0; i < 64; i++) {
            p.rect(g.x(i % 8) + 1, g.y(i / 8) + 1, s - 2, s - 2, s * .12f, i == selected || i == other ? p.line() : p.surface());
        }
        p.rect(g.x(0), g.y(8) + 4, s * 8 * Math.min(1, timeLeft / 90000f), 10, 5, timeLeft < 10000 ? p.danger() : p.accent());
        for (int i = 0; i < 64; i++) {
            float x = g.x(i % 8) + s / 2, y = g.y(i / 8) + s / 2, r = s * .34f;
            int kind = cells[i];
            if (frame != null) {
                kind = frame[0][i];
                x += frame[1][i] * s * (1 - u);
                y += frame[2][i] * s * (1 - u);
                if (frame[3][i] == 1) r *= 1 - u;
            }
            if (y > g.y(0)) Shapes.draw(p, new int[]{0, 1, 2, 3, 4, 9, 8}[kind], PALETTE[kind], x, y, r);
        }
    }
}
