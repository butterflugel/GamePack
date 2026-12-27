package com.butterflugel.gamepack;

import java.util.*;

final class Nonogram extends Game {
    int n;
    int[] cells;
    int[][] rowClues, colClues;
    transient boolean marking;
    transient int paint = -1;

    void reset() { paint = -1; }

    boolean[] picture;

    void start() {
        n = Math.min(10, new int[]{5, 8, 10}[level] + (stage - 1) / 3);
        picture = new boolean[n * n];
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

    private int longest(int[][] clues) {
        int most = 1;
        for (int[] c : clues) most = Math.max(most, c.length);
        return most;
    }

    private float[] layout(float w, float h) {
        float wide = longest(rowClues) * .62f + .2f, tall = longest(colClues) * .68f + .2f;
        float s = Math.min(w / (n + wide), h / (n + tall));
        return new float[]{s, (w - s * (n + wide)) / 2 + s * wide, (h - s * (n + tall)) / 2 + s * tall};
    }

    private void put(float x, float y, float w, float h) {
        float[] l = layout(w, h);
        int c = (int) Math.floor((x - l[1]) / l[0]), r = (int) Math.floor((y - l[2]) / l[0]);
        if (over || c < 0 || r < 0 || c >= n || r >= n) return;
        int i = r * n + c;
        if (paint < 0) paint = marking ? (cells[i] == 2 ? 0 : 2) : 1;
        if (cells[i] == 1) return;
        if (paint == 1) {
            if (picture[i]) cells[i] = 1;
            else {
                cells[i] = 2;
                paint = 3;
                shake(i);
                strike();
            }
        } else if (paint != 3) cells[i] = paint;
        for (int k = 0; k < n * n; k++) if (picture[k] && cells[k] != 1) return;
        win();
    }

    void tap(float x, float y, float w, float h) {
        paint = -1;
        put(x, y, w, h);
        paint = -1;
    }

    void move(float x, float y, float w, float h) { put(x, y, w, h); }

    void release() { paint = -1; }

    boolean undoable() { return false; }

    String[] actions() { return new String[]{"Fill", "Mark"}; }

    int selectedAction() { return marking ? 1 : 0; }

    void action(int a) { marking = a == 1; }

    String status() { return won ? "Picture complete!" : over ? "Three mistakes" : hearts() + " · Match the numbers"; }

    String help() { return "Each number is a run of filled cells in that row or column, in order, with at least one gap between runs. Drag to fill or mark several cells. Use Mark for cells you know are empty. Three wrong fills lose the level."; }

    boolean hintable() { return true; }

    boolean hint() {
        for (int i = 0; i < n * n; i++) {
            if (!picture[i] || cells[i] == 1) continue;
            cells[i] = 1;
            boolean left = false;
            for (int k = 0; k < n * n; k++) left |= picture[k] && cells[k] != 1;
            if (!left) win();
            return true;
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        float[] l = layout(w, h);
        float s = l[0], left = l[1], top = l[2];
        for (int k = 0; k < n; k++) {
            int[] row = rowClues[k].length == 0 ? new int[]{0} : rowClues[k];
            int[] col = colClues[k].length == 0 ? new int[]{0} : colClues[k];
            for (int i = 0; i < row.length; i++) {
                p.write("" + row[i], left - (row.length - i - .5f) * s * .62f - s * .1f, top + (k + .5f) * s, s * .5f,
                        matches(k) ? p.muted() : p.text());
            }
            for (int i = 0; i < col.length; i++) {
                p.write("" + col[i], left + (k + .5f) * s, top - (col.length - i - .5f) * s * .68f - s * .1f, s * .5f,
                        matches(n + k) ? p.muted() : p.text());
            }
        }
        for (int i = 0; i < n * n; i++) {
            float x = left + i % n * s + wobble(i, s), y = top + i / n * s;
            p.rect(x, y, s, s, 0, cells[i] == 1 ? p.accent() : p.surface());
            p.frame(x, y, s, s, 0, 1, p.line());
            if (cells[i] == 2) {
                p.line(x + s * .3f, y + s * .3f, x + s * .7f, y + s * .7f, s * .08f, p.muted());
                p.line(x + s * .7f, y + s * .3f, x + s * .3f, y + s * .7f, s * .08f, p.muted());
            }
        }
        for (int k = 0; k <= n; k++) {
            if (k % 5 != 0 && k != n) continue;
            p.line(left + k * s, top, left + k * s, top + n * s, 3, p.muted());
            p.line(left, top + k * s, left + n * s, top + k * s, 3, p.muted());
        }
    }
}
