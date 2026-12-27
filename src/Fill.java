package com.butterflugel.gamepack;

import java.util.*;

final class Fill extends Game {
    int n;
    ArrayList<Integer> answer = new ArrayList<>(), path = new ArrayList<>();
    boolean[] wall;

    void start() {
        n = new int[]{5, 7, 8}[level];
        ArrayList<Integer> route = new ArrayList<>(route(n, random, n * n * 40));
        int cut = 1 + level + random.nextInt(2), head = random.nextInt(cut + 1);
        answer = new ArrayList<>(route.subList(head, route.size() - (cut - head)));
        wall = new boolean[n * n];
        Arrays.fill(wall, true);
        for (int i : answer) wall[i] = false;
        path.add(answer.get(0));
    }

    static ArrayList<Integer> route(int n, Random random, int shuffles) {
        ArrayList<Integer> route = new ArrayList<>();
        for (int r = 0; r < n; r++) for (int c = 0; c < n; c++) route.add(r * n + (r % 2 == 0 ? c : n - 1 - c));
        for (int i = 0; i < shuffles; i++) {
            if (random.nextBoolean()) Collections.reverse(route);
            int end = route.get(route.size() - 1);
            List<Integer> near = new ArrayList<>();
            for (int k = 0; k < n * n; k++) {
                if (Math.abs(end / n - k / n) + Math.abs(end % n - k % n) == 1 && k != route.get(route.size() - 2)) near.add(k);
            }
            if (near.isEmpty()) continue;
            int at = route.indexOf(near.get(random.nextInt(near.size())));
            Collections.reverse(route.subList(at + 1, route.size()));
        }
        return route;
    }

    private boolean near(int a, int b) { return Math.abs(a / n - b / n) + Math.abs(a % n - b % n) == 1; }

    private void step(int at) {
        if (over || at < 0 || wall[at]) return;
        int seen = path.indexOf(at), end = answer.get(answer.size() - 1), head = path.get(path.size() - 1);
        if (seen >= 0) path.subList(seen + 1, path.size()).clear();
        else if (near(head, at) && head != end) path.add(at);
        if (path.size() == answer.size() && path.get(path.size() - 1) == end) win();
    }

    void tap(float x, float y, float w, float h) { step(new Grid(w, h, n, n).at(x, y)); }

    void move(float x, float y, float w, float h) {
        int at = new Grid(w, h, n, n).at(x, y);
        if (at < 0 || wall[at]) return;
        boolean back = path.size() > 1 && path.get(path.size() - 2) == at;
        if (back || !path.contains(at)) step(at);
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {}

    String[] actions() { return new String[]{"Restart path"}; }

    void action(int a) {
        if (!over) path.subList(1, path.size()).clear();
    }

    String status() { return won ? "Every block covered!" : "Covered " + path.size() + " / " + answer.size(); }

    String help() { return "Start at the dot and draw one path through every open block, finishing on the ring. Drag or tap neighbors. Tap an earlier block to go back."; }

    boolean hintable() { return true; }

    boolean hint() {
        int good = 0;
        while (good < path.size() && path.get(good).equals(answer.get(good))) good++;
        path.subList(Math.max(1, good), path.size()).clear();
        for (int k = 0; k < 3 && path.size() < answer.size(); k++) path.add(answer.get(path.size()));
        if (path.size() == answer.size()) win();
        return true;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) {
            if (!wall[i]) p.rect(g.x(i % n) + 3, g.y(i / n) + 3, s - 6, s - 6, s * .18f, path.contains(i) ? p.line() : p.surface());
        }
        for (int k = 1; k < path.size(); k++) {
            int a = path.get(k - 1), b = path.get(k);
            p.line(g.x(a % n) + s / 2, g.y(a / n) + s / 2, g.x(b % n) + s / 2, g.y(b / n) + s / 2, s * .3f, p.accent());
        }
        for (int k = 0; k < path.size(); k++) {
            int a = path.get(k);
            p.circle(g.x(a % n) + s / 2, g.y(a / n) + s / 2, s * (k == 0 ? .28f : .15f), p.accent());
        }
        int end = answer.get(answer.size() - 1);
        float x = g.x(end % n), y = g.y(end / n);
        p.frame(x + s * .2f, y + s * .2f, s * .6f, s * .6f, s * .3f, s * .08f, p.text());
    }
}
