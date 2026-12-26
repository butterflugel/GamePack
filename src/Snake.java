package com.butterflugel.gamepack;

import java.util.*;

final class Snake extends Game {
    private static final int COLS = 15, ROWS = 20;
    ArrayList<Integer> body = new ArrayList<>();
    int dir, wanted, food, eaten;

    void start() {
        int head = 10 * COLS + 7;
        body.add(head);
        body.add(head - 1);
        body.add(head - 2);
        drop();
    }

    private void drop() {
        do food = random.nextInt(COLS * ROWS);
        while (body.contains(food));
    }

    private int goal() { return new int[]{10, 15, 20}[level]; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return Math.max(70, new int[]{220, 170, 130}[level] - (stage - 1) * 6); }

    void tick() {
        if (over) return;
        dir = wanted;
        int x = body.get(0) % COLS + Pointers.DIRS[dir][0], y = body.get(0) / COLS + Pointers.DIRS[dir][1];
        int head = y * COLS + x;
        boolean eats = head == food;
        if (x < 0 || y < 0 || x >= COLS || y >= ROWS
                || body.subList(0, body.size() - (eats ? 0 : 1)).contains(head)) {
            over = true;
            return;
        }
        body.add(0, head);
        if (!eats) body.remove(body.size() - 1);
        else if (++eaten >= goal()) win();
        else drop();
    }

    private void steer(int next) {
        if ((next + 2) % 4 != dir) wanted = next;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        float dx = x2 - x1, dy = y2 - y1;
        if (Math.abs(dx) > Math.abs(dy)) steer(dx > 0 ? 0 : 2);
        else steer(dy > 0 ? 1 : 3);
    }

    int score() { return eaten; }

    String status() { return (over && !won ? "Game over · " : "") + "Food " + eaten + " / " + goal(); }

    String help() { return "Swipe to turn. Eat the food to grow and avoid the walls and yourself. Collect the target amount to finish the level."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, COLS, ROWS);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * COLS, s * ROWS, s * .3f, p.surface());
        p.circle(g.x(food % COLS) + s / 2, g.y(food / COLS) + s / 2, s * .38f, p.danger());
        for (int i = body.size() - 1; i >= 0; i--) {
            int c = body.get(i);
            p.rect(g.x(c % COLS) + 1, g.y(c / COLS) + 1, s - 2, s - 2, s * .3f, i == 0 ? p.accent() : 0xFF2F9E44);
        }
    }
}
