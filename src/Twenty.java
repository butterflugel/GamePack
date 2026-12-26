package com.butterflugel.gamepack;

import java.util.*;

final class Twenty extends Game {
    int[] cells = new int[16];
    int points;
    transient int[][] slides;
    transient int born = -1;

    void reset() { born = -1; }

    void start() {
        add();
        add();
    }

    private void add() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 16; i++) if (cells[i] == 0) free.add(i);
        born = free.get(random.nextInt(free.size()));
        cells[born] = random.nextInt(10) == 0 ? 4 : 2;
    }

    private int goal() { return new int[]{512, 1024, 2048}[level]; }

    private int index(int dir, int line, int k) {
        if (dir == 0) return line * 4 + 3 - k;
        if (dir == 1) return (3 - k) * 4 + line;
        if (dir == 2) return line * 4 + k;
        return k * 4 + line;
    }

    void push(int dir) {
        if (over) return;
        int[] next = new int[16];
        List<int[]> moves = new ArrayList<>();
        boolean changed = false;
        for (int line = 0; line < 4; line++) {
            int to = -1;
            boolean merged = true;
            for (int k = 0; k < 4; k++) {
                int from = index(dir, line, k), v = cells[from];
                if (v == 0) continue;
                if (!merged && next[index(dir, line, to)] == v) {
                    next[index(dir, line, to)] = v * 2;
                    points += v * 2;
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
        if (!changed) return;
        cells = next;
        slides = moves.toArray(new int[0][]);
        add();
        animate(160);
        for (int v : cells) {
            if (v >= goal()) {
                win();
                return;
            }
        }
        for (int i = 0; i < 16; i++) {
            if (cells[i] == 0 || i % 4 < 3 && cells[i] == cells[i + 1] || i < 12 && cells[i] == cells[i + 4]) return;
        }
        over = true;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        float dx = x2 - x1, dy = y2 - y1;
        if (Math.abs(dx) > Math.abs(dy)) push(dx > 0 ? 0 : 2);
        else push(dy > 0 ? 1 : 3);
    }

    int score() { return points; }

    String status() { return (won ? "Goal reached! " : over ? "No moves. " : "Make " + goal() + " · ") + "Score " + points; }

    String help() { return "Swipe to slide all tiles. Equal tiles merge into their sum. Reach the goal tile before the board fills up."; }

    private void tile(Pen p, float x, float y, float s, int v) {
        int rank = Integer.numberOfTrailingZeros(v);
        p.rect(x + 4, y + 4, s - 8, s - 8, s * .12f, PALETTE[(rank - 1) % PALETTE.length]);
        p.write("" + v, x + s / 2, y + s / 2, s * (v < 100 ? .42f : v < 1000 ? .34f : .28f), 0xFFFFFFFF);
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, 4, 4);
        float s = g.cell;
        for (int i = 0; i < 16; i++) p.rect(g.x(i % 4) + 4, g.y(i / 4) + 4, s - 8, s - 8, s * .12f, p.surface());
        if (t < 1 && slides != null) {
            for (int[] m : slides) {
                float x = g.x(m[0] % 4) + (g.x(m[1] % 4) - g.x(m[0] % 4)) * ease();
                float y = g.y(m[0] / 4) + (g.y(m[1] / 4) - g.y(m[0] / 4)) * ease();
                tile(p, x, y, s, m[2]);
            }
            return;
        }
        for (int i = 0; i < 16; i++) if (cells[i] != 0) tile(p, g.x(i % 4), g.y(i / 4), s, cells[i]);
    }
}
