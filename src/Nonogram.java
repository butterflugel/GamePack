package com.butterflugel.gamepack;

import java.util.*;

final class Nonogram extends Game {
    int n;
    int[] cells;
    int[][] rowClues, colClues;
    transient boolean marking;

    void start() {
        n = new int[]{5, 10, 12}[level];
        boolean[] picture = new boolean[n * n];
        do {
            for (int i = 0; i < n * n; i++) picture[i] = random.nextInt(100) < 58;
            rowClues = new int[n][];
            colClues = new int[n][];
            for (int k = 0; k < n; k++) {
                int[] row = new int[n], col = new int[n];
                for (int i = 0; i < n; i++) {
                    row[i] = picture[k * n + i] ? 1 : 2;
                    col[i] = picture[i * n + k] ? 1 : 2;
                }
                rowClues[k] = clue(row);
                colClues[k] = clue(col);
            }
        } while (!lineSolvable());
        cells = new int[n * n];
    }

    static int[] clue(int[] line) {
        List<Integer> runs = new ArrayList<>();
        int run = 0;
        for (int v : line) {
            if (v == 1) run++;
            else if (run > 0) {
                runs.add(run);
                run = 0;
            }
        }
        if (run > 0) runs.add(run);
        return runs.stream().mapToInt(Integer::intValue).toArray();
    }

    private boolean lineSolvable() {
        int[] grid = new int[n * n];
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int k = 0; k < n * 2; k++) {
                int[] clues = k < n ? rowClues[k] : colClues[k - n];
                int seen = 0;
                int any1 = 0, any2 = 0;
                for (int mask = 0; mask < 1 << n; mask++) {
                    boolean fits = true;
                    int[] line = new int[n];
                    for (int i = 0; i < n && fits; i++) {
                        line[i] = (mask >> i & 1) == 1 ? 1 : 2;
                        int known = grid[index(k, i)];
                        fits = known == 0 || known == line[i];
                    }
                    if (!fits || !Arrays.equals(clue(line), clues)) continue;
                    seen++;
                    any1 |= mask;
                    any2 |= ~mask;
                }
                for (int i = 0; i < n && seen > 0; i++) {
                    boolean one = (any1 >> i & 1) == 1, two = (any2 >> i & 1) == 1;
                    if (one != two && grid[index(k, i)] == 0) {
                        grid[index(k, i)] = one ? 1 : 2;
                        changed = true;
                    }
                }
            }
        }
        for (int v : grid) if (v == 0) return false;
        return true;
    }

    private int index(int k, int i) { return k < n ? k * n + i : i * n + k - n; }

    private boolean matches(int k) {
        int[] line = new int[n];
        for (int i = 0; i < n; i++) line[i] = cells[index(k, i)];
        return Arrays.equals(clue(line), k < n ? rowClues[k] : colClues[k - n]);
    }

    private Grid grid(float w, float h) { return new Grid(w, h, n + margin(), n + margin()); }

    private int margin() { return n == 5 ? 2 : 4; }

    void tap(float x, float y, float w, float h) {
        Grid g = grid(w, h);
        int at = g.at(x, y);
        int c = at % g.cols - margin(), r = at / g.cols - margin();
        if (over || at < 0 || c < 0 || r < 0) return;
        int value = marking ? 2 : 1, i = r * n + c;
        cells[i] = cells[i] == value ? 0 : value;
        for (int k = 0; k < n * 2; k++) if (!matches(k)) return;
        win();
    }

    String[] actions() { return new String[]{"Fill", "Mark ✕"}; }

    int selectedAction() { return marking ? 1 : 0; }

    void action(int a) { marking = a == 1; }

    String status() { return won ? "Picture complete!" : "Fill cells to match the numbers"; }

    String help() { return "Each number is a run of filled cells in that row or column, in order, with at least one gap between runs. Use Mark ✕ for cells you know are empty. Pictures are randomly generated patterns."; }

    void draw(Pen p, float w, float h) {
        Grid g = grid(w, h);
        float s = g.cell;
        int m = margin();
        for (int k = 0; k < n; k++) {
            float along = g.x(m + k) + s / 2, down = g.y(m + k) + s / 2;
            int[] row = rowClues[k], col = colClues[k];
            StringBuilder text = new StringBuilder();
            for (int v : row) text.append(text.length() == 0 ? "" : " ").append(v);
            float size = Math.min(s * .5f, s * m * 1.6f / Math.max(1, text.length()));
            p.write(row.length == 0 ? "0" : text.toString(), g.x(0) + s * m / 2, down, size, matches(k) ? p.muted() : p.text());
            float gap = Math.min(s * .6f, s * m / Math.max(1, col.length));
            for (int i = 0; i < Math.max(1, col.length); i++) {
                p.write(col.length == 0 ? "0" : "" + col[i], along, g.y(m) - gap * (Math.max(1, col.length) - i - .5f),
                        Math.min(s * .5f, gap * .9f), matches(n + k) ? p.muted() : p.text());
            }
        }
        for (int i = 0; i < n * n; i++) {
            float x = g.x(m + i % n), y = g.y(m + i / n);
            p.rect(x, y, s, s, 0, cells[i] == 1 ? p.accent() : p.surface());
            p.frame(x, y, s, s, 0, 1, p.line());
            if (cells[i] == 2) {
                p.line(x + s * .3f, y + s * .3f, x + s * .7f, y + s * .7f, s * .08f, p.muted());
                p.line(x + s * .7f, y + s * .3f, x + s * .3f, y + s * .7f, s * .08f, p.muted());
            }
        }
        for (int k = 0; k <= n; k += 5) {
            p.line(g.x(m + k), g.y(m), g.x(m + k), g.y(m + n), 3, p.muted());
            p.line(g.x(m), g.y(m + k), g.x(m + n), g.y(m + k), 3, p.muted());
        }
    }
}
