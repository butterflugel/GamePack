package com.butterflugel.gamepack;

import java.util.*;

final class Traffic extends Game {
    int n, moves, row;
    ArrayList<int[]> cars = new ArrayList<>();
    int[] at, first;
    private transient int held = -1, low, high;
    private transient boolean pressed;
    private transient float startX, startY, drag;
    private transient int tipCar = -1, tipTo;

    void reset() {
        held = tipCar = -1;
        pressed = false;
    }

    void start() {
        n = level == 2 ? 7 : 6;
        row = 2;
        int target = new int[]{4, 9, 11}[level];
        int best = -1;
        for (int attempt = 0; attempt < (level == 2 ? 30 : 60) && best < target; attempt++) {
            ArrayList<int[]> list = new ArrayList<>();
            ArrayList<Integer> spots = new ArrayList<>();
            boolean[] used = new boolean[n * n];
            add(list, spots, used, 1, row, 2, random.nextInt(n - 3));
            int count = new int[]{7, 10, 13}[level];
            for (int k = 0; k < 200 && list.size() < count; k++) {
                int flat = random.nextInt(2), length = random.nextInt(4) == 0 ? 3 : 2, line = random.nextInt(n);
                if (flat == 1 && line == row) continue;
                add(list, spots, used, flat, line, length, random.nextInt(n - length + 1));
            }
            long origin = 0;
            for (int i = 0; i < spots.size(); i++) origin |= (long) spots.get(i) << i * 3;
            long[] result = farthest(list, origin);
            if (result[1] > best) {
                best = (int) result[1];
                cars = list;
                at = new int[list.size()];
                for (int i = 0; i < at.length; i++) at[i] = (int) (result[0] >> i * 3 & 7);
            }
        }
        if (best < 1) {
            start();
            return;
        }
        first = at.clone();
    }

    private void add(List<int[]> list, List<Integer> spots, boolean[] used, int flat, int line, int length, int from) {
        for (int k = from; k < from + length; k++) if (used[flat == 1 ? line * n + k : k * n + line]) return;
        for (int k = from; k < from + length; k++) used[flat == 1 ? line * n + k : k * n + line] = true;
        list.add(new int[]{flat, line, length});
        spots.add(from);
    }

    private List<Long> next(List<int[]> list, long state) {
        boolean[] used = new boolean[n * n];
        for (int i = 0; i < list.size(); i++) {
            int[] c = list.get(i);
            int from = (int) (state >> i * 3 & 7);
            for (int k = from; k < from + c[2]; k++) used[c[0] == 1 ? c[1] * n + k : k * n + c[1]] = true;
        }
        List<Long> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            int[] c = list.get(i);
            int from = (int) (state >> i * 3 & 7);
            for (int dir = -1; dir <= 1; dir += 2) {
                for (int to = from + dir; to >= 0 && to + c[2] <= n; to += dir) {
                    int edge = dir < 0 ? to : to + c[2] - 1;
                    if (used[c[0] == 1 ? c[1] * n + edge : edge * n + c[1]]) break;
                    out.add(state & ~(7L << i * 3) | (long) to << i * 3);
                }
            }
        }
        return out;
    }

    private long[] farthest(List<int[]> list, long origin) {
        int limit = level == 2 ? 9000 : 20000;
        ArrayList<Long> all = new ArrayList<>();
        HashSet<Long> seen = new HashSet<>();
        all.add(origin);
        seen.add(origin);
        for (int i = 0; i < all.size() && all.size() < limit; i++) {
            for (long s : next(list, all.get(i))) if (seen.add(s)) all.add(s);
        }
        HashMap<Long, Integer> distance = new HashMap<>();
        ArrayList<Long> queue = new ArrayList<>();
        for (long s : all) {
            if ((s & 7) != n - 2) continue;
            distance.put(s, 0);
            queue.add(s);
        }
        long far = origin;
        int most = 0;
        for (int i = 0; i < queue.size(); i++) {
            long s = queue.get(i);
            int d = distance.get(s);
            if (d > most) {
                most = d;
                far = s;
            }
            if (d >= new int[]{4, 9, 16}[level]) break;
            for (long o : next(list, s)) {
                if (!seen.contains(o) || distance.containsKey(o)) continue;
                distance.put(o, d + 1);
                queue.add(o);
            }
        }
        return new long[]{far, most};
    }

    private boolean free(int self, int cell) {
        for (int i = 0; i < cars.size(); i++) {
            if (i == self) continue;
            int[] c = cars.get(i);
            for (int k = at[i]; k < at[i] + c[2]; k++) if ((c[0] == 1 ? c[1] * n + k : k * n + c[1]) == cell) return false;
        }
        return true;
    }

    void move(float x, float y, float w, float h) {
        if (over) return;
        Grid g = new Grid(w, h, n, n);
        if (!pressed) {
            pressed = true;
            int cell = g.at(x, y);
            for (int i = 0; cell >= 0 && i < cars.size(); i++) {
                if (free(-1, cell) || !covers(i, cell)) continue;
                int[] c = cars.get(i);
                held = i;
                startX = x;
                startY = y;
                low = high = at[i];
                while (low > 0 && free(i, c[0] == 1 ? c[1] * n + low - 1 : (low - 1) * n + c[1])) low--;
                while (high + c[2] < n && free(i, c[0] == 1 ? c[1] * n + high + c[2] : (high + c[2]) * n + c[1])) high++;
            }
        }
        if (held < 0) return;
        float moved = (cars.get(held)[0] == 1 ? x - startX : y - startY) / g.cell;
        drag = Math.max(low - at[held], Math.min(high - at[held], moved));
    }

    private boolean covers(int i, int cell) {
        int[] c = cars.get(i);
        int line = c[0] == 1 ? cell / n : cell % n, along = c[0] == 1 ? cell % n : cell / n;
        return line == c[1] && along >= at[i] && along < at[i] + c[2];
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (held < 0) return;
        int to = at[held] + Math.round(drag);
        if (to != at[held]) {
            at[held] = to;
            moves++;
            tipCar = -1;
        }
        held = -1;
        if (at[0] == n - 2) escape();
    }

    void release() {
        pressed = false;
        held = -1;
    }

    String[] actions() { return new String[]{"Restart puzzle"}; }

    void action(int a) {
        if (over) return;
        at = first.clone();
        moves = 0;
        reset();
    }

    String status() { return won ? "Road clear!" : "Moves " + moves; }

    String help() { return "Drag vehicles along their own direction to open a path, then drive the red car out through the exit on the right."; }

    private void escape() {
        win();
        animate(800);
    }

    boolean hintable() { return true; }

    boolean hint() {
        long origin = 0;
        for (int i = 0; i < at.length; i++) origin |= (long) at[i] << i * 3;
        HashMap<Long, Long> firstStep = new HashMap<>();
        ArrayList<Long> queue = new ArrayList<>();
        firstStep.put(origin, origin);
        queue.add(origin);
        for (int k = 0; k < queue.size() && queue.size() < 200000; k++) {
            long state = queue.get(k);
            for (long o : next(cars, state)) {
                if (firstStep.containsKey(o)) continue;
                firstStep.put(o, state == origin ? o : firstStep.get(state));
                if ((o & 7) == n - 2) {
                    long step = firstStep.get(o);
                    for (int i = 0; i < at.length; i++) {
                        int to = (int) (step >> i * 3 & 7);
                        if (to != at[i]) {
                            tipCar = i;
                            tipTo = to;
                        }
                    }
                    return true;
                }
                queue.add(o);
            }
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * n, s * n, s * .15f, p.surface());
        p.rect(g.x(n) - 5, g.y(row), 10, s, 4, p.danger());
        int[] colors = {0xFF1C7ED6, 0xFF2F9E44, 0xFFF08C00, 0xFF9C36B5, 0xFF0C8599, 0xFF846358, 0xFF5C7CFA, 0xFF495057};
        for (int i = 0; i < cars.size(); i++) {
            int[] c = cars.get(i);
            float along = at[i] + (i == held ? drag : 0);
            if (i == 0 && won) along += t * t * (n + 1);
            float x = c[0] == 1 ? g.x(0) + along * s : g.x(c[1]), y = c[0] == 1 ? g.y(c[1]) : g.y(0) + along * s;
            float cw = c[0] == 1 ? c[2] * s : s, ch = c[0] == 1 ? s : c[2] * s;
            if (i == 0) {
                p.rect(x + s * .2f, y + 1, s * .35f, s - 2, s * .08f, 0xFF212529);
                p.rect(x + cw - s * .55f, y + 1, s * .35f, s - 2, s * .08f, 0xFF212529);
                p.rect(x + 3, y + 7, cw - 6, s - 14, s * .3f, 0xFFE03131);
                p.rect(x + cw * .34f, y + s * .2f, cw * .34f, s * .6f, s * .16f, 0xFFD0EBFF);
                p.rect(x + cw * .42f, y + s * .2f, cw * .16f, s * .6f, 0, 0xFFC92A2A);
                p.circle(x + cw - s * .14f, y + s * .3f, s * .07f, 0xFFFFE066);
                p.circle(x + cw - s * .14f, y + s * .7f, s * .07f, 0xFFFFE066);
            } else {
                p.rect(x + 4, y + 4, cw - 8, ch - 8, s * .25f, colors[(i - 1) % colors.length]);
                p.rect(x + s * .2f, y + s * .2f, cw - s * .4f, ch - s * .4f, s * .15f, 0x33FFFFFF);
            }
            if (i == tipCar) {
                float tx = c[0] == 1 ? g.x(tipTo) : x, ty = c[0] == 1 ? y : g.y(tipTo);
                p.frame(tx + 4, ty + 4, cw - 8, ch - 8, s * .25f, 8, 0xFFF76707);
            }
        }
    }
}
