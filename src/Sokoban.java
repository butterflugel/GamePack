package com.butterflugel.gamepack;

import java.util.*;

final class Sokoban extends Game {
    int n, player, moves;
    boolean[] wall, goal, box;
    private int firstPlayer;
    private boolean[] firstBox;
    private transient int wasPlayer = -1, boxTo = -1;
    private transient int[] advice;

    void reset() {
        wasPlayer = boxTo = -1;
        advice = null;
    }

    void start() {
        n = new int[]{7, 8, 9}[level];
        int boxes = new int[]{2, 3, 3}[level], best = -1;
        for (int attempt = 0; attempt < new int[]{8, 10, 12}[level]; attempt++) {
            boolean[] walls = new boolean[n * n], goals = new boolean[n * n];
            for (int i = 0; i < n * n; i++) {
                walls[i] = i < n || i >= n * (n - 1) || i % n == 0 || i % n == n - 1 || random.nextInt(100) < new int[]{12, 18, 22}[level];
            }
            wall = walls;
            List<Integer> floor = new ArrayList<>();
            for (int i = 0; i < n * n; i++) if (!walls[i]) floor.add(i);
            Collections.shuffle(floor, random);
            if (floor.size() < boxes * 3) continue;
            long target = 0;
            for (int i = 0; i < boxes; i++) {
                goals[floor.get(i)] = true;
                target |= 1L << i * 7;
            }
            int[] placed = new int[boxes];
            for (int i = 0; i < boxes; i++) placed[i] = floor.get(i);
            HashMap<Long, Integer> depth = new HashMap<>();
            ArrayList<Long> queue = new ArrayList<>();
            for (int cell : floor) {
                boolean[] crates = new boolean[n * n];
                for (int b : placed) crates[b] = true;
                if (crates[cell]) continue;
                long key = key(crates, cell);
                if (depth.putIfAbsent(key, 0) == null) queue.add(key);
            }
            for (int k = 0; k < queue.size() && queue.size() < 60000; k++) {
                long state = queue.get(k);
                boolean[] crates = crates(state);
                boolean[] reach = reach(crates, (int) (state & 127));
                for (int at = 0; at < n * n; at++) {
                    if (!reach[at]) continue;
                    for (int d : dirs()) {
                        int back = at - d, crate = at + d;
                        if (walls[back] || crates[back] || !crates[crate]) continue;
                        boolean[] next = crates.clone();
                        next[crate] = false;
                        next[at] = true;
                        long key = key(next, back);
                        if (depth.putIfAbsent(key, depth.get(state) + 1) != null) continue;
                        queue.add(key);
                        int off = 0;
                        for (int i = 0; i < n * n; i++) if (next[i] && !goals[i]) off++;
                        int score = (depth.get(state) + 1) * 4 + off;
                        if (off == boxes && score > best) {
                            best = score;
                            firstBox = next;
                            firstPlayer = back;
                            goal = goals;
                            box = walls;
                        }
                    }
                }
            }
        }
        if (best < 0) {
            start();
            return;
        }
        wall = box;
        box = firstBox.clone();
        player = firstPlayer;
    }

    private boolean[] reach(boolean[] crates, int from) {
        boolean[] seen = new boolean[n * n];
        int[] queue = new int[n * n];
        int head = 0, tail = 0;
        queue[tail++] = from;
        seen[from] = true;
        while (head < tail) {
            int at = queue[head++];
            for (int d : dirs()) {
                int to = at + d;
                if (seen[to] || wall[to] || crates[to]) continue;
                seen[to] = true;
                queue[tail++] = to;
            }
        }
        return seen;
    }

    private long key(boolean[] crates, int at) {
        boolean[] reach = reach(crates, at);
        int low = 0;
        while (!reach[low]) low++;
        long key = 0;
        for (int i = 0; i < n * n; i++) if (crates[i]) key = key << 7 | i;
        return key << 7 | low;
    }

    private boolean[] crates(long state) {
        boolean[] crates = new boolean[n * n];
        for (long rest = state >> 7; rest != 0; rest >>= 7) crates[(int) (rest & 127)] = true;
        return crates;
    }

    boolean hintable() { return true; }

    boolean hint() {
        HashMap<Long, int[]> first = new HashMap<>();
        ArrayList<Long> queue = new ArrayList<>();
        ArrayList<Integer> stands = new ArrayList<>();
        long origin = key(box, player);
        first.put(origin, null);
        queue.add(origin);
        for (int k = 0; k < queue.size() && queue.size() < 200000; k++) {
            long state = queue.get(k);
            boolean[] crates = crates(state);
            boolean[] reach = reach(crates, k == 0 ? player : (int) (state & 127));
            for (int at = 0; at < n * n; at++) {
                if (!reach[at]) continue;
                for (int d : dirs()) {
                    int crate = at + d;
                    if (!crates[crate] || wall[crate + d] || crates[crate + d]) continue;
                    boolean[] next = crates.clone();
                    next[crate] = false;
                    next[crate + d] = true;
                    long key = key(next, crate);
                    if (first.containsKey(key)) continue;
                    int[] step = k == 0 ? new int[]{at, crate, crate + d} : first.get(state);
                    first.put(key, step);
                    queue.add(key);
                    boolean done = true;
                    for (int i = 0; i < n * n; i++) done &= !next[i] || goal[i];
                    if (done) {
                        advice = step;
                        return true;
                    }
                }
            }
        }
        return false;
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
            advice = null;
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
        if (advice != null) {
            p.circle(g.x(advice[0] % n) + s / 2, g.y(advice[0] / n) + s / 2, s * .22f, 0x99F08C00);
            p.frame(g.x(advice[2] % n) + 4, g.y(advice[2] / n) + 4, s - 8, s - 8, s * .14f, 7, 0xFFF08C00);
        }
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
