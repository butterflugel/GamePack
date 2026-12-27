package com.butterflugel.gamepack;

import java.util.*;

final class Snake extends Game {
    private int cols, rows;
    ArrayList<Integer> body = new ArrayList<>(), turns = new ArrayList<>();
    int dir, food, eaten;
    private transient boolean anchored;
    private transient float anchorX, anchorY;

    void reset() { anchored = false; }

    void start() {
        cols = new int[]{13, 15, 18}[level];
        rows = new int[]{17, 21, 25}[level];
        spawn();
        drop();
    }

    private void spawn() {
        body.clear();
        turns.clear();
        dir = 0;
        int head = rows / 2 * cols + cols / 2;
        body.add(head);
        body.add(head - 1);
        body.add(head - 2);
    }

    private void drop() {
        do food = random.nextInt(cols * rows);
        while (body.contains(food));
    }

    private int goal() { return new int[]{10, 15, 20}[level]; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return Math.max(70, new int[]{210, 165, 125}[level] - (stage - 1) * 6); }

    void tick() {
        if (over) return;
        if (!turns.isEmpty()) dir = turns.remove(0);
        int x = body.get(0) % cols + Pointers.DIRS[dir][0], y = body.get(0) / cols + Pointers.DIRS[dir][1];
        int head = y * cols + x;
        boolean eats = head == food;
        if (x < 0 || y < 0 || x >= cols || y >= rows
                || body.subList(0, body.size() - (eats ? 0 : 1)).contains(head)) {
            if (!strike()) {
                spawn();
                if (body.contains(food)) drop();
            }
            return;
        }
        body.add(0, head);
        if (!eats) body.remove(body.size() - 1);
        else if (++eaten >= goal()) win();
        else drop();
    }

    private void steer(int next) {
        int last = turns.isEmpty() ? dir : turns.get(turns.size() - 1);
        if (turns.size() < 2 && next % 2 != last % 2) turns.add(next);
    }

    void move(float x, float y, float w, float h) {
        if (!anchored) {
            anchored = true;
            anchorX = x;
            anchorY = y;
            return;
        }
        float dx = x - anchorX, dy = y - anchorY;
        if (Math.max(Math.abs(dx), Math.abs(dy)) < w * .025f) return;
        if (Math.abs(dx) > Math.abs(dy)) steer(dx > 0 ? 0 : 2);
        else steer(dy > 0 ? 1 : 3);
        anchorX = x;
        anchorY = y;
    }

    void release() { anchored = false; }

    int score() { return eaten; }

    String status() { return (over && !won ? "Game over · " : hearts() + " · ") + "Food " + eaten + " / " + goal(); }

    String help() { return "Swipe to turn; keep your finger down and swipe again for quick turns. Eat the food and avoid the walls and yourself."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, cols, rows);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * cols, s * rows, s * .3f, p.surface());
        p.circle(g.x(food % cols) + s / 2, g.y(food / cols) + s / 2, s * .38f, p.danger());
        for (int i = body.size() - 1; i >= 0; i--) {
            int c = body.get(i);
            p.rect(g.x(c % cols) + 1, g.y(c / cols) + 1, s - 2, s - 2, s * .3f, i == 0 ? p.accent() : 0xFF2F9E44);
        }
    }
}
