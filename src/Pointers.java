package com.butterflugel.gamepack;

import java.util.*;

final class Pointers extends Game {
    static final int[][] DIRS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    int cols, rows;
    ArrayList<ArrayList<Integer>> arrows = new ArrayList<>();
    ArrayList<Integer> facing = new ArrayList<>();
    transient ArrayList<Integer> leaving;
    transient int leavingDir, blocked = -1;

    private transient int advised = -1;

    void reset() { blocked = advised = -1; }

    void start() {
        cols = new int[]{9, 11, 13}[level];
        rows = new int[]{12, 15, 18}[level];
        boolean[] used = new boolean[cols * rows];
        while (place(used, 4 + random.nextInt(6 + level * 3))) {}
    }

    private boolean place(boolean[] used, int want) {
        List<int[]> options = new ArrayList<>();
        for (int head = 0; head < cols * rows; head++) {
            if (used[head]) continue;
            for (int dir = 0; dir < 4; dir++) {
                int neck = next(head, (dir + 2) % 4);
                if (neck < 0 || used[neck]) continue;
                Set<Integer> ray = ray(head, dir);
                boolean clear = true;
                for (int c : ray) clear &= !used[c];
                if (clear) options.add(new int[]{head, dir, neck, ray.size() * 4 + random.nextInt(9)});
            }
        }
        if (options.isEmpty()) return false;
        options.sort((a, b) -> b[3] - a[3]);
        int[] pick = options.get(random.nextInt(Math.max(1, options.size() / 5)));
        Set<Integer> ray = ray(pick[0], pick[1]);
        ArrayList<Integer> body = new ArrayList<>(Arrays.asList(pick[0], pick[2]));
        while (body.size() < want) {
            int tip = body.get(body.size() - 1), best = -1, score = 99;
            for (int way = 0; way < 4; way++) {
                int cell = next(tip, way);
                if (cell < 0 || used[cell] || ray.contains(cell) || body.contains(cell)) continue;
                int open = 0;
                for (int d = 0; d < 4; d++) {
                    int near = next(cell, d);
                    if (near >= 0 && !used[near] && !body.contains(near)) open++;
                }
                int value = open * 2 + random.nextInt(3);
                if (value < score) {
                    score = value;
                    best = cell;
                }
            }
            if (best < 0) break;
            body.add(best);
        }
        for (int c : body) used[c] = true;
        arrows.add(body);
        facing.add(pick[1]);
        return true;
    }

    private int next(int cell, int dir) {
        int c = cell % cols + DIRS[dir][0], r = cell / cols + DIRS[dir][1];
        return c < 0 || r < 0 || c >= cols || r >= rows ? -1 : r * cols + c;
    }

    private Set<Integer> ray(int head, int dir) {
        Set<Integer> out = new HashSet<>();
        for (int c = next(head, dir); c >= 0; c = next(c, dir)) out.add(c);
        return out;
    }

    boolean free(int i) {
        Set<Integer> ray = ray(arrows.get(i).get(0), facing.get(i));
        for (ArrayList<Integer> other : arrows) for (int c : other) if (ray.contains(c)) return false;
        return true;
    }

    void release(int i) {
        leaving = arrows.remove(i);
        leavingDir = facing.remove(i);
        blocked = advised = -1;
        animate(420);
        if (arrows.isEmpty()) win();
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, cols, rows).at(x, y);
        for (int i = 0; !over && i < arrows.size(); i++) {
            if (!arrows.get(i).contains(at)) continue;
            if (free(i)) release(i);
            else {
                blocked = i;
                shake(i);
                strike();
            }
            return;
        }
    }

    String status() { return won ? "All released!" : over ? "Three blocked taps" : hearts() + " · Left " + arrows.size(); }

    boolean undoable() { return false; }

    String help() { return "Tap a pointer to release it. It leaves only if the whole path in front of its head is empty. Tapping a blocked one costs a life."; }

    private void arrow(Pen p, Grid g, List<Float> xs, List<Float> ys, int dir, int color) {
        float s = g.cell;
        for (int k = 1; k < xs.size(); k++) p.line(xs.get(k - 1), ys.get(k - 1), xs.get(k), ys.get(k), s * .16f, color);
        float x = xs.get(0), y = ys.get(0), dx = DIRS[dir][0] * s * .3f, dy = DIRS[dir][1] * s * .3f;
        p.poly(color, x + dx * 1.4f, y + dy * 1.4f, x - dy, y + dx, x + dy, y - dx);
    }

    private float cx(Grid g, int cell) { return g.x(cell % cols) + g.cell / 2; }

    private float cy(Grid g, int cell) { return g.y(cell / cols) + g.cell / 2; }

    boolean hintable() { return true; }

    boolean hint() {
        for (int i = arrows.size() - 1; i >= 0; i--) {
            if (!free(i)) continue;
            advised = i;
            return true;
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, cols, rows);
        for (int i = 0; i < arrows.size(); i++) {
            List<Float> xs = new ArrayList<>(), ys = new ArrayList<>();
            for (int c : arrows.get(i)) {
                xs.add(cx(g, c) + wobble(i, g.cell));
                ys.add(cy(g, c));
            }
            arrow(p, g, xs, ys, facing.get(i), i == blocked ? p.danger() : i == advised ? 0xFFF08C00 : p.text());
        }
        if (t < 1 && leaving != null) {
            float slide = ease() * (Math.max(cols, rows) + leaving.size()) * g.cell;
            List<Float> xs = new ArrayList<>(), ys = new ArrayList<>();
            float hx = cx(g, leaving.get(0)) + DIRS[leavingDir][0] * slide, hy = cy(g, leaving.get(0)) + DIRS[leavingDir][1] * slide;
            float room = (leaving.size() - 1) * g.cell;
            xs.add(hx);
            ys.add(hy);
            float x = hx, y = hy, back = Math.min(room, slide);
            x -= DIRS[leavingDir][0] * back;
            y -= DIRS[leavingDir][1] * back;
            xs.add(x);
            ys.add(y);
            float rest = room - back;
            for (int k = 1; k < leaving.size() && rest > 0; k++) {
                float part = Math.min(1, rest / g.cell);
                float tx = cx(g, leaving.get(k - 1)) + (cx(g, leaving.get(k)) - cx(g, leaving.get(k - 1))) * part;
                float ty = cy(g, leaving.get(k - 1)) + (cy(g, leaving.get(k)) - cy(g, leaving.get(k - 1))) * part;
                xs.add(tx);
                ys.add(ty);
                rest -= g.cell;
            }
            arrow(p, g, xs, ys, leavingDir, p.accent());
        }
    }
}
