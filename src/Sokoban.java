package com.butterflugel.gamepack;

import java.util.*;

final class Sokoban extends Game {
    int n, player, moves;
    boolean[] wall, goal, box;
    private int firstPlayer;
    private boolean[] firstBox;
    private transient int wasPlayer = -1, boxTo = -1;

    void reset() { wasPlayer = boxTo = -1; }

    void start() {
        n = new int[]{7, 8, 10}[level];
        int boxes = 2 + level;
        int best = -1;
        for (int attempt = 0; attempt < 60; attempt++) {
            boolean[] walls = new boolean[n * n], goals = new boolean[n * n];
            for (int i = 0; i < n * n; i++) {
                walls[i] = i < n || i >= n * (n - 1) || i % n == 0 || i % n == n - 1 || random.nextInt(100) < 10;
            }
            List<Integer> floor = new ArrayList<>();
            for (int i = 0; i < n * n; i++) if (!walls[i]) floor.add(i);
            Collections.shuffle(floor, random);
            boolean[] crates = new boolean[n * n];
            for (int i = 0; i < boxes; i++) goals[floor.get(i)] = crates[floor.get(i)] = true;
            int at = floor.get(boxes);
            for (int pull = 0; pull < 500; pull++) {
                int d = dirs()[random.nextInt(4)], back = at - d, crate = at + d;
                if (walls[back] || crates[back]) continue;
                if (crates[crate] && random.nextInt(100) < 70) {
                    crates[crate] = false;
                    crates[at] = true;
                }
                at = back;
            }
            int score = 0;
            for (int i = 0; i < n * n; i++) {
                if (!crates[i]) continue;
                int near = n * 2;
                for (int j = 0; j < n * n; j++) {
                    if (goals[j]) near = Math.min(near, Math.abs(i / n - j / n) + Math.abs(i % n - j % n));
                }
                score += near;
            }
            if (score > best) {
                best = score;
                wall = walls;
                goal = goals;
                box = crates;
                player = at;
            }
        }
        if (best <= 0) {
            start();
            return;
        }
        firstPlayer = player;
        firstBox = box.clone();
    }

    int[] dirs() { return new int[]{1, n, -1, -n}; }

    void step(int dir) {
        if (over) return;
        int d = dirs()[dir], next = player + d;
        if (wall[next]) return;
        boxTo = -1;
        if (box[next]) {
            if (wall[next + d] || box[next + d]) return;
            box[next] = false;
            box[next + d] = true;
            boxTo = next + d;
        }
        wasPlayer = player;
        player = next;
        moves++;
        animate(130);
        for (int i = 0; i < n * n; i++) if (goal[i] && !box[i]) return;
        win();
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        float dx = x2 - x1, dy = y2 - y1;
        step(Math.abs(dx) > Math.abs(dy) ? dx > 0 ? 0 : 2 : dy > 0 ? 1 : 3);
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, n, n).at(x, y);
        for (int dir = 0; dir < 4; dir++) {
            if (at == player + dirs()[dir]) {
                step(dir);
                return;
            }
        }
    }

    String[] actions() { return new String[]{"Restart level"}; }

    void action(int a) {
        if (won) return;
        player = firstPlayer;
        box = firstBox.clone();
        moves = 0;
        over = false;
        reset();
    }

    String status() { return won ? "Solved!" : "Moves " + moves; }

    String help() { return "Push every crate onto a marked spot. Swipe or tap a neighboring square. You can push one crate at a time and never pull."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) {
            float x = g.x(i % n), y = g.y(i / n);
            if (wall[i]) p.rect(x + 1, y + 1, s - 2, s - 2, s * .15f, p.muted());
            else {
                p.rect(x, y, s, s, 0, p.surface());
                if (goal[i]) p.circle(x + s / 2, y + s / 2, s * .16f, p.accent());
            }
        }
        float u = t < 1 && wasPlayer >= 0 ? ease() : 1;
        for (int i = 0; i < n * n; i++) {
            if (!box[i]) continue;
            float x = g.x(i % n), y = g.y(i / n);
            if (i == boxTo && u < 1) {
                x = g.x(player % n) + (x - g.x(player % n)) * u;
                y = g.y(player / n) + (y - g.y(player / n)) * u;
            }
            p.rect(x + s * .1f, y + s * .1f, s * .8f, s * .8f, s * .14f, goal[i] ? 0xFF2F9E44 : 0xFFB7791F);
            p.frame(x + s * .22f, y + s * .22f, s * .56f, s * .56f, s * .06f, s * .06f, 0x66000000);
        }
        float x = g.x(player % n), y = g.y(player / n);
        if (u < 1) {
            x = g.x(wasPlayer % n) + (x - g.x(wasPlayer % n)) * u;
            y = g.y(wasPlayer / n) + (y - g.y(wasPlayer / n)) * u;
        }
        p.circle(x + s / 2, y + s / 2, s * .34f, p.accent());
        p.circle(x + s * .4f, y + s * .43f, s * .06f, 0xFFFFFFFF);
        p.circle(x + s * .6f, y + s * .43f, s * .06f, 0xFFFFFFFF);
    }
}
