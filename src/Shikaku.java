package com.butterflugel.gamepack;

import java.util.*;

final class Shikaku extends Game {
    int n;
    int[] clues;
    ArrayList<int[]> boxes = new ArrayList<>(), answer = new ArrayList<>();
    private transient int anchor = -1, end = -1;
    private transient int[] wrong;

    void reset() { anchor = end = -1; }

    void start() {
        n = new int[]{5, 8, 10}[level];
        clues = new int[n * n];
        split(0, 0, n, n, new int[]{6, 9, 12}[level]);
        for (int[] b : answer) {
            int r = b[1] + random.nextInt(b[3] - b[1] + 1), c = b[0] + random.nextInt(b[2] - b[0] + 1);
            clues[r * n + c] = area(b);
        }
    }

    private void split(int x, int y, int w, int h, int most) {
        List<int[]> cuts = new ArrayList<>();
        for (int k = 1; k < w; k++) if (k * h >= 2 && (w - k) * h >= 2) cuts.add(new int[]{1, k});
        for (int k = 1; k < h; k++) if (k * w >= 2 && (h - k) * w >= 2) cuts.add(new int[]{0, k});
        if (cuts.isEmpty() || w * h <= most && (w * h <= 3 || random.nextInt(3) == 0)) {
            answer.add(new int[]{x, y, x + w - 1, y + h - 1});
            return;
        }
        int[] cut = cuts.get(random.nextInt(cuts.size()));
        if (cut[0] == 1) {
            split(x, y, cut[1], h, most);
            split(x + cut[1], y, w - cut[1], h, most);
        } else {
            split(x, y, w, cut[1], most);
            split(x, y + cut[1], w, h - cut[1], most);
        }
    }

    private int area(int[] b) { return (b[2] - b[0] + 1) * (b[3] - b[1] + 1); }

    private int[] box(int a, int b) {
        return new int[]{Math.min(a % n, b % n), Math.min(a / n, b / n), Math.max(a % n, b % n), Math.max(a / n, b / n)};
    }

    private boolean overlap(int[] a, int[] b) { return a[0] <= b[2] && b[0] <= a[2] && a[1] <= b[3] && b[1] <= a[3]; }

    void claim(int[] b) {
        if (over) return;
        int found = 0, value = 0;
        for (int r = b[1]; r <= b[3]; r++) {
            for (int c = b[0]; c <= b[2]; c++) {
                if (clues[r * n + c] == 0) continue;
                found++;
                value = clues[r * n + c];
            }
        }
        if (found != 1 || value != area(b)) {
            wrong = b;
            shake(0);
            strike();
            return;
        }
        boxes.removeIf(other -> overlap(other, b));
        boxes.add(b);
        int covered = 0;
        for (int[] other : boxes) covered += area(other);
        if (covered == n * n) win();
    }

    private Grid grid(float w, float h) { return new Grid(w, h, n, n); }

    void tap(float x, float y, float w, float h) {
        int at = grid(w, h).at(x, y);
        if (over || at < 0) return;
        int[] one = box(at, at);
        boxes.removeIf(other -> overlap(other, one));
    }

    void move(float x, float y, float w, float h) {
        int at = grid(w, h).at(x, y);
        if (over || at < 0) return;
        if (anchor < 0) anchor = at;
        end = at;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (anchor >= 0 && end != anchor) claim(box(anchor, end));
        anchor = end = -1;
    }

    void release() { anchor = end = -1; }

    boolean undoable() { return false; }

    String status() { return won ? "Solved!" : over ? "Three wrong boxes" : hearts() + (anchor >= 0 ? " · Size " + area(box(anchor, end)) : " · Drag to draw boxes"); }

    String help() { return "Split the grid into rectangles. Each holds exactly one number, equal to its size. Drag to draw, tap to remove. Three wrong boxes lose the level."; }

    private void paint(Pen p, Grid g, int[] b, int fill, int edge) {
        float x = g.x(b[0]) + 3, y = g.y(b[1]) + 3, w = (b[2] - b[0] + 1) * g.cell - 6, h = (b[3] - b[1] + 1) * g.cell - 6;
        p.rect(x, y, w, h, g.cell * .15f, fill);
        p.frame(x, y, w, h, g.cell * .15f, 4, edge);
    }

    boolean hintable() { return true; }

    boolean hint() {
        for (int[] want : answer) {
            boolean there = false;
            for (int[] b : boxes) there |= java.util.Arrays.equals(b, want);
            if (there) continue;
            claim(want.clone());
            return true;
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        Grid g = grid(w, h);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) {
            p.rect(g.x(i % n), g.y(i / n), s, s, 0, p.surface());
            p.frame(g.x(i % n), g.y(i / n), s, s, 0, 1, p.line());
        }
        for (int[] b : boxes) {
            int color = PALETTE[(b[0] * 3 + b[1] * 5) % PALETTE.length];
            paint(p, g, b, (color & 0x00FFFFFF) | 0x55000000, color);
        }
        if (anchor >= 0) paint(p, g, box(anchor, end), (p.accent() & 0x00FFFFFF) | 0x44000000, p.accent());
        if (t < 1 && wrong != null) paint(p, g, wrong, (p.danger() & 0x00FFFFFF) | 0x44000000, p.danger());
        for (int i = 0; i < n * n; i++) {
            if (clues[i] != 0) p.write("" + clues[i], g.x(i % n) + s / 2, g.y(i / n) + s / 2, s * .55f, p.text());
        }
    }
}
