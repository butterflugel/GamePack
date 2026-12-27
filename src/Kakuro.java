package com.butterflugel.gamepack;

import java.util.*;

final class Kakuro extends Game {
    int n;
    boolean[] white, given;
    int[] solution, cells;
    private transient int selected = -1, wrong = -1, wrongValue;
    private transient int budget;

    void reset() { selected = wrong = -1; }

    void start() {
        n = new int[]{6, 8, 9}[level];
        do layout();
        while (!fill(0, new int[]{20000}));
        given = new boolean[n * n];
        while (true) {
            int[] trial = new int[n * n];
            for (int i = 0; i < n * n; i++) if (given[i]) trial[i] = solution[i];
            int[] other = new int[n * n];
            budget = 40000;
            int found = count(trial, 2, other);
            if (found == 1 && budget > 0) break;
            List<Integer> choices = new ArrayList<>();
            for (int i = 0; i < n * n; i++) if (white[i] && !given[i] && (found < 2 || other[i] != solution[i])) choices.add(i);
            given[choices.get(random.nextInt(choices.size()))] = true;
        }
        cells = new int[n * n];
        for (int i = 0; i < n * n; i++) if (given[i]) cells[i] = solution[i];
    }

    private void layout() {
        white = new boolean[n * n];
        solution = new int[n * n];
        for (int i = 0; i < n * n; i++) white[i] = i >= n && i % n != 0 && random.nextInt(100) >= 24;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = 0; i < n * n; i++) {
                if (white[i] && (run(i, 1).size() < 2 || run(i, n).size() < 2)) {
                    white[i] = false;
                    changed = true;
                }
            }
        }
        int total = 0;
        for (boolean b : white) if (b) total++;
        if (total < (n - 1) * (n - 1) / 2) layout();
    }

    private List<Integer> run(int at, int step) {
        List<Integer> out = new ArrayList<>();
        int start = at;
        while (start - step >= 0 && white[start - step] && (step != 1 || (start - step) / n == at / n)) start -= step;
        for (int i = start; i < n * n && white[i] && (step != 1 || i / n == at / n); i += step) out.add(i);
        return out;
    }

    private int used(int[] g, int at) {
        int mask = 0;
        for (int i : run(at, 1)) mask |= 1 << g[i];
        for (int i : run(at, n)) mask |= 1 << g[i];
        return mask;
    }

    private boolean fill(int at, int[] tries) {
        if (at == n * n) return true;
        if (!white[at]) return fill(at + 1, tries);
        List<Integer> digits = new ArrayList<>(Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9));
        Collections.shuffle(digits, random);
        int mask = used(solution, at);
        for (int v : digits) {
            if ((mask & 1 << v) != 0 || tries[0]-- <= 0) continue;
            solution[at] = v;
            if (fill(at + 1, tries)) return true;
            solution[at] = 0;
        }
        return false;
    }

    private int options(int[] g, int at) {
        int mask = 0x3FE & ~used(g, at);
        for (int step : new int[]{1, n}) {
            int target = 0, placed = 0, empty = 0, taken = 0;
            for (int i : run(at, step)) {
                target += solution[i];
                if (g[i] == 0) empty++;
                else {
                    placed += g[i];
                    taken |= 1 << g[i];
                }
            }
            for (int v = 1; v <= 9; v++) {
                if ((mask & 1 << v) == 0) continue;
                int need = target - placed - v, rest = empty - 1, low = 0, high = 0;
                for (int d = 1, k = 0; d <= 9 && k < rest; d++) {
                    if (d == v || (taken & 1 << d) != 0) continue;
                    low += d;
                    k++;
                }
                for (int d = 9, k = 0; d > 0 && k < rest; d--) {
                    if (d == v || (taken & 1 << d) != 0) continue;
                    high += d;
                    k++;
                }
                if (need < low || need > high) mask &= ~(1 << v);
            }
        }
        return mask;
    }

    int count(int[] g, int limit, int[] other) {
        if (budget-- <= 0) return 0;
        int best = -1, mask = 0, fewest = 10;
        for (int i = 0; i < n * n; i++) {
            if (!white[i] || g[i] != 0) continue;
            int m = options(g, i), size = Integer.bitCount(m);
            if (size < fewest) {
                fewest = size;
                best = i;
                mask = m;
            }
        }
        if (best < 0) {
            if (!Arrays.equals(g, solution)) System.arraycopy(g, 0, other, 0, g.length);
            return 1;
        }
        int found = 0;
        for (int v = 1; v <= 9 && found < limit; v++) {
            if ((mask & 1 << v) == 0) continue;
            g[best] = v;
            found += count(g, limit - found, other);
        }
        g[best] = 0;
        return found;
    }

    String[] actions() { return new String[]{"1", "2", "3", "4", "5", "6", "7", "8", "9"}; }

    void action(int a) {
        if (over || selected < 0 || cells[selected] != 0) return;
        if (solution[selected] != a + 1) {
            wrong = selected;
            wrongValue = a + 1;
            shake(selected);
            strike();
            return;
        }
        cells[selected] = a + 1;
        for (int i = 0; i < n * n; i++) if (white[i] && cells[i] == 0) return;
        win();
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, n, n).at(x, y);
        selected = at >= 0 && white[at] ? at : -1;
    }

    boolean undoable() { return false; }

    String status() { return won ? "Solved!" : over ? "Three mistakes" : hearts() + " · Pick a cell, then a number"; }

    String help() { return "Each run of white cells must add up to its clue without repeating a digit. The clue top-right is for the row; bottom-left is for the column. Three wrong digits lose the level."; }

    private int sum(int at, int step) {
        int next = at + step;
        if (next >= n * n || !white[next] || step == 1 && next / n != at / n) return 0;
        int total = 0;
        for (int i : run(next, step)) total += solution[i];
        return total;
    }

    boolean hintable() { return true; }

    boolean hint() {
        int at = selected >= 0 && cells[selected] == 0 ? selected : -1;
        for (int i = 0; at < 0 && i < n * n; i++) if (white[i] && cells[i] == 0) at = i;
        if (at < 0) return false;
        selected = at;
        action(solution[at] - 1);
        return true;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        for (int i = 0; i < n * n; i++) {
            float x = g.x(i % n), y = g.y(i / n);
            if (white[i]) {
                boolean peer = selected >= 0 && (run(selected, 1).contains(i) || run(selected, n).contains(i));
                p.rect(x, y, s, s, 0, p.surface());
                if (i == selected || peer) p.rect(x, y, s, s, 0, (p.accent() & 0x00FFFFFF) | (i == selected ? 0x80000000 : 0x28000000));
                if (cells[i] != 0) p.write("" + cells[i], x + s / 2, y + s / 2, s * .6f, given[i] ? p.muted() : p.text());
                else if (i == wrong && t < 1) p.write("" + wrongValue, x + s / 2 + wobble(i, s), y + s / 2, s * .6f, p.danger());
            } else {
                int across = sum(i, 1), down = sum(i, n);
                p.rect(x, y, s, s, 0, p.line());
                if (across + down > 0) p.line(x, y, x + s, y + s, 2, p.muted());
                if (across > 0) p.write("" + across, x + s * .68f, y + s * .3f, s * .3f, p.text());
                if (down > 0) p.write("" + down, x + s * .32f, y + s * .72f, s * .3f, p.text());
            }
            p.frame(x, y, s, s, 0, 1.5f, p.muted());
        }
    }
}
