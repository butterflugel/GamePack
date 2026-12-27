package com.butterflugel.gamepack;

import java.util.*;

final class Connect extends Game {
    int n;
    ArrayList<ArrayList<Integer>> answer = new ArrayList<>(), paths = new ArrayList<>();
    transient int active = -1;

    void reset() { active = -1; }

    void start() {
        n = new int[]{5, 7, 9}[level];
        List<List<Integer>> parts = null;
        for (int attempt = 0; parts == null; attempt++) {
            parts = split(Fill.route(n, random, n * n * 20), attempt < 1500 ? level : attempt < 3000 ? level / 2 : 0);
        }
        for (List<Integer> part : parts) {
            answer.add(new ArrayList<>(part));
            paths.add(new ArrayList<>());
        }
    }

    private boolean beside(int a, int b) { return Math.abs(a / n - b / n) + Math.abs(a % n - b % n) == 1; }

    private int turns(List<Integer> part) {
        int count = 0;
        for (int i = 2; i < part.size(); i++) if (part.get(i) - part.get(i - 1) != part.get(i - 1) - part.get(i - 2)) count++;
        return count;
    }

    private List<List<Integer>> split(List<Integer> route, int twist) {
        List<List<Integer>> parts = new ArrayList<>();
        List<Integer> part = new ArrayList<>();
        int limit = 5 + random.nextInt(n + 1);
        for (int cell : route) {
            boolean touches = false;
            for (int i = 0; i < part.size() - 1; i++) touches |= beside(part.get(i), cell);
            if (touches || part.size() >= limit) {
                if (part.size() < 3) return null;
                parts.add(part);
                part = new ArrayList<>();
                limit = 5 + random.nextInt(n + 1);
            }
            part.add(cell);
        }
        if (part.size() < 3) return null;
        parts.add(part);
        int bent = 0;
        for (List<Integer> p : parts) if (turns(p) >= 2) bent++;
        if (parts.size() > PALETTE.length || bent * 3 < parts.size() * twist) return null;
        return parts;
    }

    private int endpoint(int cell) {
        for (int i = 0; i < answer.size(); i++) {
            ArrayList<Integer> a = answer.get(i);
            if (a.get(0) == cell || a.get(a.size() - 1) == cell) return i;
        }
        return -1;
    }

    private boolean joined(int i) {
        ArrayList<Integer> path = paths.get(i), a = answer.get(i);
        if (path.size() < 2) return false;
        return path.contains(a.get(0)) && path.contains(a.get(a.size() - 1));
    }

    private void grab(int cell) {
        int end = endpoint(cell);
        if (end >= 0) {
            active = end;
            paths.get(end).clear();
            paths.get(end).add(cell);
            return;
        }
        for (int i = 0; i < paths.size(); i++) {
            int k = paths.get(i).indexOf(cell);
            if (k < 0) continue;
            active = i;
            paths.get(i).subList(k + 1, paths.get(i).size()).clear();
        }
    }

    private void extend(int cell) {
        ArrayList<Integer> path = paths.get(active);
        int head = path.get(path.size() - 1), known = path.indexOf(cell), end = endpoint(cell);
        if (known >= 0) {
            path.subList(known + 1, path.size()).clear();
            return;
        }
        if (joined(active) || Math.abs(head / n - cell / n) + Math.abs(head % n - cell % n) != 1) return;
        if (end >= 0 && end != active) return;
        for (int i = 0; i < paths.size(); i++) {
            int k = paths.get(i).indexOf(cell);
            if (i != active && k >= 0) paths.get(i).subList(k, paths.get(i).size()).clear();
        }
        path.add(cell);
    }

    void move(float x, float y, float w, float h) {
        int cell = new Grid(w, h, n, n).at(x, y);
        if (over || cell < 0) return;
        if (active < 0) grab(cell);
        else extend(cell);
        int covered = 0;
        for (int i = 0; i < paths.size(); i++) {
            if (!joined(i)) return;
            covered += paths.get(i).size();
        }
        if (covered == n * n) win();
    }

    void tap(float x, float y, float w, float h) {
        active = -1;
        move(x, y, w, h);
        active = -1;
    }

    void release() { active = -1; }

    String status() {
        int done = 0, covered = 0;
        for (int i = 0; i < paths.size(); i++) {
            if (joined(i)) done++;
            covered += paths.get(i).size();
        }
        return won ? "All connected!" : "Pairs " + done + " / " + paths.size() + " · Filled " + covered * 100 / (n * n) + "%";
    }

    String help() { return "Drag from a numbered dot to its twin. Paths cannot cross, and every square must be filled to finish."; }

    boolean hintable() { return true; }

    boolean hint() {
        for (int i = 0; i < paths.size(); i++) {
            if (paths.get(i).equals(answer.get(i))) continue;
            for (int cell : answer.get(i)) {
                for (ArrayList<Integer> other : paths) {
                    int k = other.indexOf(cell);
                    if (k >= 0) other.subList(k, other.size()).clear();
                }
            }
            paths.set(i, new ArrayList<>(answer.get(i)));
            int covered = 0;
            for (int k = 0; k < paths.size(); k++) {
                if (!joined(k)) return true;
                covered += paths.get(k).size();
            }
            if (covered == n * n) win();
            return true;
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) p.rect(g.x(i % n) + 2, g.y(i / n) + 2, s - 4, s - 4, s * .15f, p.surface());
        for (int i = 0; i < answer.size(); i++) {
            int color = PALETTE[i % PALETTE.length];
            ArrayList<Integer> path = paths.get(i), a = answer.get(i);
            for (int k = 1; k < path.size(); k++) {
                int from = path.get(k - 1), to = path.get(k);
                p.line(g.x(from % n) + s / 2, g.y(from / n) + s / 2, g.x(to % n) + s / 2, g.y(to / n) + s / 2, s * .3f, color);
            }
            for (int end : new int[]{a.get(0), a.get(a.size() - 1)}) {
                float x = g.x(end % n) + s / 2, y = g.y(end / n) + s / 2;
                p.circle(x, y, s * .32f, color);
                p.write("" + (i + 1), x, y, s * .32f, 0xFFFFFFFF);
            }
        }
    }
}
