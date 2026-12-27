package com.butterflugel.gamepack;

import java.util.*;

final class Twenty extends Game {
    int n;
    int[] cells;
    int points;
    transient int[][] slides;
    transient int born = -1;

    void reset() { born = advised = -1; }

    void start() {
        n = level == 2 ? 5 : 4;
        cells = new int[n * n];
        if (level == 2) cells[12] = -1;
        if (level == 1) add();
        add();
        add();
    }

    private void add() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < n * n; i++) if (cells[i] == 0) free.add(i);
        born = free.get(random.nextInt(free.size()));
        cells[born] = random.nextInt(10) == 0 ? 4 : 2;
    }

    boolean endless() { return true; }

    private int index(int dir, int line, int k) {
        if (dir == 0) return line * n + n - 1 - k;
        if (dir == 1) return (n - 1 - k) * n + line;
        if (dir == 2) return line * n + k;
        return k * n + line;
    }

    private boolean slide(int dir, int[] next, List<int[]> moves) {
        boolean changed = false;
        for (int line = 0; line < n; line++) {
            int to = -1;
            boolean merged = true;
            for (int k = 0; k < n; k++) {
                int from = index(dir, line, k), v = cells[from];
                if (v == 0) continue;
                if (v < 0) {
                    next[from] = v;
                    to = k;
                    merged = true;
                    continue;
                }
                if (!merged && next[index(dir, line, to)] == v) {
                    next[index(dir, line, to)] = v * 2;
                    merged = true;
                } else {
                    next[index(dir, line, ++to)] = v;
                    merged = false;
                }
                int target = index(dir, line, to);
                changed |= target != from;
                moves.add(new int[]{from, target, v});
            }
        }
        return changed;
    }

    void push(int dir) {
        if (over) return;
        int[] next = new int[n * n];
        List<int[]> moves = new ArrayList<>();
        if (!slide(dir, next, moves)) return;
        for (int i = 0; i < moves.size(); i++) {
            int[] m = moves.get(i);
            for (int k = 0; k < i; k++) if (moves.get(k)[1] == m[1]) points += m[2] * 2;
        }
        cells = next;
        advised = -1;
        slides = moves.toArray(new int[0][]);
        add();
        animate(160);
        for (int d = 0; d < 4; d++) if (slide(d, new int[n * n], new ArrayList<>())) return;
        over = true;
    }

    boolean hintable() { return true; }

    boolean hint() {
        int most = -1;
        for (int d = 0; d < 4; d++) {
            int[] next = new int[n * n];
            if (!slide(d, next, new ArrayList<>())) continue;
            int free = 0;
            for (int v : next) if (v == 0) free++;
            free = free * 4 + (d < 2 ? 1 : 0);
            if (free > most) {
                most = free;
                advised = d;
            }
        }
        return most >= 0;
    }

    private transient int advised = -1;

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        float dx = x2 - x1, dy = y2 - y1;
        if (Math.abs(dx) > Math.abs(dy)) push(dx > 0 ? 0 : 2);
        else push(dy > 0 ? 1 : 3);
    }

    int score() { return points; }

    String status() { return (over ? "No moves. " : advised >= 0 ? "Try swiping " + new String[]{"right", "down", "left", "up"}[advised] + " · " : "") + "Score " + points; }

    String help() { return "Swipe to slide all tiles. Equal tiles merge into their sum. Score as high as you can before the board fills up."; }

    private void tile(Pen p, float x, float y, float s, int v) {
        int rank = Integer.numberOfTrailingZeros(v);
        p.rect(x + 4, y + 4, s - 8, s - 8, s * .12f, PALETTE[(rank - 1) % PALETTE.length]);
        p.write("" + v, x + s / 2, y + s / 2, s * (v < 100 ? .42f : v < 1000 ? .34f : .28f), 0xFFFFFFFF);
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) p.rect(g.x(i % n) + 4, g.y(i / n) + 4, s - 8, s - 8, s * .12f, cells[i] < 0 ? p.muted() : p.surface());
        if (t < 1 && slides != null) {
            for (int[] m : slides) {
                float x = g.x(m[0] % n) + (g.x(m[1] % n) - g.x(m[0] % n)) * ease();
                float y = g.y(m[0] / n) + (g.y(m[1] / n) - g.y(m[0] / n)) * ease();
                tile(p, x, y, s, m[2]);
            }
            return;
        }
        for (int i = 0; i < n * n; i++) if (cells[i] > 0) tile(p, g.x(i % n), g.y(i / n), s, cells[i]);
    }
}
