package com.butterflugel.gamepack;

import java.util.*;

final class Dots extends Game {
    int n, you, cpu, last = -1;
    boolean[] lines;
    int[] owner;
    boolean computer;
    private transient int advised = -1, preview = -1;

    void reset() { advised = preview = -1; }

    void start() {
        n = new int[]{3, 4, 5}[level];
        lines = new boolean[2 * n * (n + 1)];
        owner = new int[n * n];
    }

    private int[] sides(int box) {
        int r = box / n, c = box % n, down = n * (n + 1);
        return new int[]{r * n + c, (r + 1) * n + c, down + r * (n + 1) + c, down + r * (n + 1) + c + 1};
    }

    private int count(boolean[] set, int box) {
        int total = 0;
        for (int e : sides(box)) if (set[e]) total++;
        return total;
    }

    private void claim(int edge) {
        if (lines[edge]) return;
        lines[edge] = true;
        last = edge;
        advised = -1;
        boolean scored = false;
        for (int b = 0; b < n * n; b++) {
            if (owner[b] != 0 || count(lines, b) < 4) continue;
            owner[b] = computer ? -1 : 1;
            if (computer) cpu++;
            else you++;
            scored = true;
        }
        animate(220);
        if (you + cpu == n * n) {
            over = true;
            won = you > cpu;
        } else if (!scored) computer = !computer;
    }

    private int taken(boolean[] set, int edge) {
        boolean[] copy = set.clone();
        copy[edge] = true;
        int total = 0;
        boolean more = true;
        while (more) {
            more = false;
            for (int b = 0; b < n * n; b++) {
                if (count(copy, b) != 3) continue;
                for (int e : sides(b)) copy[e] = true;
                total++;
                more = true;
            }
        }
        return total;
    }

    private int choose(int skill) {
        List<Integer> free = new ArrayList<>();
        for (int e = 0; e < lines.length; e++) if (!lines[e]) free.add(e);
        Collections.shuffle(free, random);
        for (int b = 0; b < n * n; b++) {
            if (count(lines, b) == 3) for (int e : sides(b)) if (!lines[e]) return e;
        }
        if (skill == 0 && random.nextBoolean()) return free.get(0);
        for (int e : free) {
            boolean safe = true;
            for (int b = 0; b < n * n; b++) for (int side : sides(b)) if (side == e && count(lines, b) == 2) safe = false;
            if (safe) return e;
        }
        int best = free.get(0), least = 99;
        if (skill < 2) return best;
        for (int e : free) {
            int cost = taken(lines, e);
            if (cost < least) {
                least = cost;
                best = e;
            }
        }
        return best;
    }

    boolean thinking() { return !over && computer; }

    void think() {
        try {
            Thread.sleep(350);
        } catch (InterruptedException ignored) {}
        claim(choose(level));
    }

    private float[] edge(Grid g, int e) {
        boolean flat = e < n * (n + 1);
        int k = flat ? e : e - n * (n + 1);
        int r = flat ? k / n : k / (n + 1), c = flat ? k % n : k % (n + 1);
        float x = g.x(c) + g.cell / 2, y = g.y(r) + g.cell / 2;
        return new float[]{x, y, flat ? x + g.cell : x, flat ? y : y + g.cell};
    }

    private Grid grid(float w, float h) { return new Grid(w, h, n + 1, n + 1); }

    private int near(float x, float y, float w, float h) {
        Grid g = grid(w, h);
        int best = -1;
        float nearest = g.cell * .4f;
        for (int e = 0; e < lines.length; e++) {
            float[] a = edge(g, e);
            float u = Math.max(.15f, Math.min(.85f, ((x - a[0]) * (a[2] - a[0]) + (y - a[1]) * (a[3] - a[1])) / (g.cell * g.cell)));
            float d = (float) Math.hypot(a[0] + (a[2] - a[0]) * u - x, a[1] + (a[3] - a[1]) * u - y);
            if (d < nearest) {
                nearest = d;
                best = e;
            }
        }
        return best < 0 || lines[best] ? -1 : best;
    }

    void press(float x, float y, float w, float h) { preview = over || computer ? -1 : near(x, y, w, h); }

    void move(float x, float y, float w, float h) { press(x, y, w, h); }

    void tap(float x, float y, float w, float h) {
        press(x, y, w, h);
        commit();
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) { commit(); }

    void release() { preview = -1; }

    private void commit() {
        if (preview >= 0 && !computer && !over) claim(preview);
        preview = -1;
    }

    boolean hintable() { return true; }

    boolean hint() {
        if (computer) return false;
        advised = choose(2);
        return true;
    }

    String status() { return (won ? "You win! " : over ? you == cpu ? "Draw " : "You lose " : computer ? "Computer's turn · " : "Your turn · ") + "You " + you + " · CPU " + cpu; }

    String help() { return "Take turns drawing lines between dots. Closing a box wins it and another turn. Most boxes wins."; }

    void draw(Pen p, float w, float h) {
        Grid g = grid(w, h);
        float s = g.cell;
        for (int b = 0; b < n * n; b++) {
            if (owner[b] == 0) continue;
            float x = g.x(b % n) + s / 2, y = g.y(b / n) + s / 2;
            p.rect(x + 6, y + 6, s - 12, s - 12, s * .12f, ((owner[b] > 0 ? p.accent() : p.danger()) & 0x00FFFFFF) | 0x66000000);
        }
        for (int e = 0; e < lines.length; e++) {
            float[] a = edge(g, e);
            if (lines[e]) {
                float grow = e == last ? ease() : 1;
                p.line(a[0], a[1], a[0] + (a[2] - a[0]) * grow, a[1] + (a[3] - a[1]) * grow, s * .09f, e == last ? 0xFFF08C00 : p.text());
            } else if (e == preview) p.line(a[0], a[1], a[2], a[3], s * .09f, p.accent());
            else p.line(a[0], a[1], a[2], a[3], s * (e == advised ? .09f : .03f), e == advised ? 0xFFF08C00 : p.line());
        }
        for (int i = 0; i < (n + 1) * (n + 1); i++) p.circle(g.x(i % (n + 1)) + s / 2, g.y(i / (n + 1)) + s / 2, s * .09f, p.text());
    }
}
