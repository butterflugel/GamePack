package com.butterflugel.gamepack;

import java.util.*;

final class Lights extends Game {
    int n, moves, limit;
    boolean[] on, first;
    private transient int pressed = -1;

    void reset() { pressed = -1; }

    void start() {
        n = 4 + level;
        on = new boolean[n * n];
        Arrays.fill(on, true);
        int count = new int[]{4, 8, 13}[level] + Math.min(stage - 1, 12) / 3;
        List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < n * n; i++) cells.add(i);
        do {
            Collections.shuffle(cells, random);
            for (int i = 0; i < count; i++) flip(cells.get(i));
        } while (all());
        first = on.clone();
        limit = count * 2;
    }

    private void flip(int at) {
        for (int i = 0; i < n * n; i++) if (Math.abs(i / n - at / n) + Math.abs(i % n - at % n) <= 1) on[i] = !on[i];
    }

    private boolean all() {
        for (boolean b : on) if (!b) return false;
        return true;
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, n, n).at(x, y);
        if (over || at < 0) return;
        flip(at);
        moves++;
        pressed = at;
        animate(200);
        if (all()) win();
        else if (moves >= limit) over = true;
    }

    String[] actions() { return new String[]{"Restart board"}; }

    void action(int a) {
        if (over) return;
        on = first.clone();
        pressed = -1;
    }

    boolean undoable() { return false; }

    String status() { return won ? "All lit!" : over ? "Out of moves" : "Moves left " + (limit - moves); }

    String help() { return "Turn every light on. Tapping a square flips it and its four neighbors. You have a limited number of moves."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) {
            float x = g.x(i % n), y = g.y(i / n), pad = 4;
            boolean near = pressed >= 0 && Math.abs(i / n - pressed / n) + Math.abs(i % n - pressed % n) <= 1;
            if (near && t < 1) pad += s * .12f * (float) Math.sin(Math.PI * t);
            p.rect(x + pad, y + pad, s - pad * 2, s - pad * 2, s * .18f, on[i] ? 0xFFFFD43B : p.line());
            if (on[i]) p.circle(x + s / 2, y + s / 2, s * .2f, 0xFFFFF3BF);
        }
    }
}
