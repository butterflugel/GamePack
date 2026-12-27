package com.butterflugel.gamepack;

import java.util.*;

final class Sudoku extends Game {
    int[] cells = new int[81], solution = new int[81], notes = new int[81];
    boolean[] given = new boolean[81];
    transient int selected = -1;
    transient boolean noting;

    void reset() { selected = -1; }

    private transient int wrong = -1, wrongValue;

    void start() {
        List<Integer> digits = order(9), rows = lines(), cols = lines();
        for (int i = 0; i < 81; i++) {
            int r = rows.get(i / 9), c = cols.get(i % 9);
            solution[i] = digits.get((r * 3 + r / 3 + c) % 9) + 1;
        }
        cells = solution.clone();
        int holes = new int[]{34, 46, 54}[level];
        for (int i : order(81)) {
            if (holes == 0) break;
            int old = cells[i];
            cells[i] = 0;
            if (solutions(cells.clone(), 2) != 1) cells[i] = old;
            else holes--;
        }
        for (int i = 0; i < 81; i++) given[i] = cells[i] != 0;
    }

    private List<Integer> order(int n) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(i);
        Collections.shuffle(list, random);
        return list;
    }

    private List<Integer> lines() {
        List<Integer> list = new ArrayList<>();
        for (int band : order(3)) for (int line : order(3)) list.add(band * 3 + line);
        return list;
    }

    static int used(int[] g, int i) {
        int mask = 0, r = i / 9, c = i % 9;
        for (int k = 0; k < 9; k++) {
            mask |= 1 << g[r * 9 + k];
            mask |= 1 << g[k * 9 + c];
            mask |= 1 << g[(r / 3 * 3 + k / 3) * 9 + c / 3 * 3 + k % 3];
        }
        return mask;
    }

    static int solutions(int[] g, int limit) {
        int best = -1, mask = 0, fewest = 10;
        for (int i = 0; i < 81; i++) {
            if (g[i] != 0) continue;
            int m = used(g, i), free = 9 - Integer.bitCount(m >> 1);
            if (free < fewest) {
                fewest = free;
                best = i;
                mask = m;
            }
        }
        if (best < 0) return 1;
        int found = 0;
        for (int v = 1; v <= 9 && found < limit; v++) {
            if ((mask & 1 << v) != 0) continue;
            g[best] = v;
            found += solutions(g, limit - found);
        }
        g[best] = 0;
        return found;
    }

    boolean enabled(int a) {
        if (a > 8) return true;
        int placed = 0;
        for (int i = 0; i < 81; i++) if (cells[i] == a + 1 && solution[i] == a + 1) placed++;
        return placed < 9;
    }

    String status() { return won ? "Solved!" : over ? "Three mistakes" : hearts() + (noting ? " · Notes on" : " · Pick a cell, then a number"); }

    boolean undoable() { return false; }

    String help() { return "Fill every row, column and 3×3 box with the digits 1 to 9 without repeats. Three wrong digits lose the level. Notes lets you pencil in candidates."; }

    String[] actions() { return new String[]{"1", "2", "3", "4", "5", "6", "7", "8", "9", "Erase", "Notes"}; }

    int selectedAction() { return noting ? 10 : -1; }

    void action(int a) {
        if (a == 10) {
            noting = !noting;
            return;
        }
        if (over || selected < 0 || given[selected] || !enabled(a)) return;
        if (a == 9) {
            cells[selected] = 0;
            notes[selected] = 0;
        } else if (noting) {
            if (cells[selected] == 0) notes[selected] ^= 1 << a;
        } else if (solution[selected] == a + 1) {
            cells[selected] = a + 1;
            if (Arrays.equals(cells, solution)) win();
        } else if (cells[selected] == 0) {
            wrong = selected;
            wrongValue = a + 1;
            shake(selected);
            strike();
        }
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, 9, 9).at(x, y);
        selected = at;
    }

    boolean hintable() { return true; }

    boolean hint() {
        int at = selected >= 0 && cells[selected] == 0 ? selected : -1;
        for (int i = 0; at < 0 && i < 81; i++) if (cells[i] == 0) at = i;
        if (at < 0) return false;
        selected = at;
        cells[at] = solution[at];
        if (Arrays.equals(cells, solution)) win();
        return true;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, 9, 9);
        float s = g.cell;
        for (int i = 0; i < 81; i++) {
            float x = g.x(i % 9), y = g.y(i / 9);
            p.rect(x, y, s, s, 0, p.surface());
            if (selected >= 0) {
                boolean peer = i / 9 == selected / 9 || i % 9 == selected % 9
                        || i / 27 == selected / 27 && i % 9 / 3 == selected % 9 / 3;
                boolean same = cells[selected] != 0 && cells[i] == cells[selected];
                if (i == selected) p.rect(x, y, s, s, 0, (p.accent() & 0x00FFFFFF) | 0x80000000);
                else if (same) p.rect(x, y, s, s, 0, (p.accent() & 0x00FFFFFF) | 0x50000000);
                else if (peer) p.rect(x, y, s, s, 0, (p.accent() & 0x00FFFFFF) | 0x20000000);
            }
            p.frame(x, y, s, s, 0, 1, p.line());
            if (t < 1 && i == wrong) {
                p.rect(x, y, s, s, 0, (p.danger() & 0x00FFFFFF) | 0x60000000);
                p.write("" + wrongValue, x + s / 2 + wobble(i, s), y + s / 2, s * .6f, p.danger());
            } else if (cells[i] != 0) {
                int color = given[i] || cells[i] == solution[i] ? p.text() : p.danger();
                p.write("" + cells[i], x + s / 2, y + s / 2, s * .6f, color);
            } else {
                for (int n = 0; n < 9; n++) {
                    if ((notes[i] & 1 << n) != 0) {
                        p.write("" + (n + 1), x + s * (n % 3 * .3f + .2f), y + s * (n / 3 * .3f + .2f), s * .24f, p.muted());
                    }
                }
            }
        }
        for (int k = 0; k <= 9; k += 3) {
            p.line(g.x(k), g.y(0), g.x(k), g.y(9), s * .06f, p.muted());
            p.line(g.x(0), g.y(k), g.x(9), g.y(k), s * .06f, p.muted());
        }
    }
}
