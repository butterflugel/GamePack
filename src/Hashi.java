package com.butterflugel.gamepack;

import java.util.*;

final class Hashi extends Game {
    int n;
    ArrayList<Integer> islands = new ArrayList<>();
    ArrayList<int[]> edges = new ArrayList<>();
    int[] need, have, answer;
    private transient int from = -1, to = -1;

    void reset() { from = to = -1; }

    void start() {
        n = new int[]{7, 9, 11}[level];
        int want = new int[]{10, 17, 26}[level];
        int[] map;
        List<int[]> links;
        do {
            map = new int[n * n];
            links = new ArrayList<>();
            islands.clear();
            int first = random.nextInt(n * n);
            islands.add(first);
            map[first] = 1;
            for (int attempt = 0; attempt < 3000 && islands.size() < want; attempt++) {
                int a = islands.get(random.nextInt(islands.size())), dir = random.nextInt(4), length = 2 + random.nextInt(4);
                int dc = new int[]{1, -1, 0, 0}[dir], dr = new int[]{0, 0, 1, -1}[dir];
                int c = a % n + dc * length, r = a / n + dr * length;
                if (c < 0 || r < 0 || c >= n || r >= n) continue;
                boolean clear = true;
                for (int k = 1; k <= length; k++) clear &= map[(a / n + dr * k) * n + a % n + dc * k] == 0;
                int b = r * n + c;
                for (int other : islands) clear &= Math.abs(other / n - r) + Math.abs(other % n - c) > 1;
                if (!clear) continue;
                for (int k = 1; k < length; k++) map[(a / n + dr * k) * n + a % n + dc * k] = 2;
                map[b] = 1;
                islands.add(b);
                links.add(new int[]{a, b, 1 + random.nextInt(2)});
            }
        } while (islands.size() < want * 3 / 4);
        Collections.sort(islands);
        for (int i = 0; i < islands.size(); i++) {
            int a = islands.get(i);
            for (int step : new int[]{1, n}) {
                for (int b = a + step; b < n * n && (step == n || b / n == a / n); b += step) {
                    int j = islands.indexOf(b);
                    if (j >= 0) {
                        edges.add(new int[]{i, j});
                        break;
                    }
                }
            }
        }
        need = new int[islands.size()];
        have = new int[edges.size()];
        answer = new int[edges.size()];
        for (int[] link : links) {
            int a = islands.indexOf(link[0]), b = islands.indexOf(link[1]);
            need[a] += link[2];
            need[b] += link[2];
            for (int e = 0; e < edges.size(); e++) {
                if (edges.get(e)[0] == Math.min(a, b) && edges.get(e)[1] == Math.max(a, b)) answer[e] = link[2];
            }
        }
    }

    private int degree(int i) {
        int total = 0;
        for (int e = 0; e < edges.size(); e++) if (edges.get(e)[0] == i || edges.get(e)[1] == i) total += have[e];
        return total;
    }

    private boolean crosses(int e, int f) {
        int a = islands.get(edges.get(e)[0]), b = islands.get(edges.get(e)[1]);
        int c = islands.get(edges.get(f)[0]), d = islands.get(edges.get(f)[1]);
        boolean flat = a / n == b / n;
        if (flat == (c / n == d / n)) return false;
        if (!flat) return crosses(f, e);
        return c % n > a % n && c % n < b % n && a / n > c / n && a / n < d / n;
    }

    void toggle(int e) {
        if (over) return;
        if (have[e] == 0) {
            for (int f = 0; f < edges.size(); f++) {
                if (have[f] > 0 && crosses(e, f)) {
                    shake(edges.get(e)[0], edges.get(e)[1]);
                    return;
                }
            }
        }
        have[e] = (have[e] + 1) % 3;
        for (int i = 0; i < islands.size(); i++) if (degree(i) != need[i]) return;
        Set<Integer> seen = new HashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(0);
        seen.add(0);
        while (!queue.isEmpty()) {
            int i = queue.poll();
            for (int k = 0; k < edges.size(); k++) {
                if (have[k] == 0) continue;
                int[] edge = edges.get(k);
                int other = edge[0] == i ? edge[1] : edge[1] == i ? edge[0] : -1;
                if (other >= 0 && seen.add(other)) queue.add(other);
            }
        }
        if (seen.size() == islands.size()) win();
    }

    private float px(Grid g, int island) { return g.x(islands.get(island) % n) + g.cell / 2; }

    private float py(Grid g, int island) { return g.y(islands.get(island) / n) + g.cell / 2; }

    void tap(float x, float y, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        int best = -1;
        float nearest = g.cell * .5f;
        for (int e = 0; e < edges.size(); e++) {
            int a = edges.get(e)[0], b = edges.get(e)[1];
            float ax = px(g, a), ay = py(g, a), dx = px(g, b) - ax, dy = py(g, b) - ay;
            float u = Math.max(.15f, Math.min(.85f, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
            float d = (float) Math.hypot(ax + dx * u - x, ay + dy * u - y);
            if (d < nearest) {
                nearest = d;
                best = e;
            }
        }
        if (best >= 0) toggle(best);
    }

    private int island(float x, float y, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        return islands.indexOf(g.at(x, y));
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        int a = island(x1, y1, w, h);
        if (a < 0) return;
        float dx = x2 - x1, dy = y2 - y1;
        Grid g = new Grid(w, h, n, n);
        for (int e = 0; e < edges.size(); e++) {
            int[] edge = edges.get(e);
            if (edge[0] != a && edge[1] != a) continue;
            int b = edge[0] == a ? edge[1] : edge[0];
            float ex = px(g, b) - px(g, a), ey = py(g, b) - py(g, a);
            if (ex * dx + ey * dy > .8f * Math.hypot(ex, ey) * Math.hypot(dx, dy)) {
                toggle(e);
                return;
            }
        }
    }

    String status() {
        int done = 0;
        for (int i = 0; i < islands.size(); i++) if (degree(i) == need[i]) done++;
        return won ? "All connected!" : "Islands done " + done + " / " + islands.size();
    }

    String help() { return "Link islands with bridges so each has as many as its number, at most two between a pair. Bridges cannot cross and every island must be connected. Tap between islands, or drag from one toward another."; }

    boolean hintable() { return true; }

    boolean hint() {
        for (int e = 0; e < edges.size(); e++) {
            if (have[e] == answer[e]) continue;
            for (int f = 0; f < edges.size(); f++) if (answer[e] > 0 && have[f] > 0 && crosses(e, f)) have[f] = 0;
            have[e] = (answer[e] + 2) % 3;
            toggle(e);
            return true;
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        for (int e = 0; e < edges.size(); e++) {
            int a = edges.get(e)[0], b = edges.get(e)[1];
            boolean flat = islands.get(a) / n == islands.get(b) / n;
            for (int k = 0; k < have[e]; k++) {
                float shift = have[e] == 2 ? (k == 0 ? -s * .12f : s * .12f) : 0;
                p.line(px(g, a) + (flat ? 0 : shift), py(g, a) + (flat ? shift : 0),
                        px(g, b) + (flat ? 0 : shift), py(g, b) + (flat ? shift : 0), s * .08f, p.text());
            }
        }
        for (int i = 0; i < islands.size(); i++) {
            float x = px(g, i) + wobble(i, s), y = py(g, i);
            int degree = degree(i);
            p.circle(x, y, s * .42f, degree == need[i] ? p.accent() : degree > need[i] ? p.danger() : p.muted());
            p.circle(x, y, s * .35f, degree == need[i] ? p.accent() : p.surface());
            p.write("" + need[i], x, y, s * .45f, degree == need[i] ? 0xFFFFFFFF : p.text());
        }
    }
}
