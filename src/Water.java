package com.butterflugel.gamepack;

import java.util.*;

final class Water extends Game {
    int[][] tubes;
    transient int selected = -1;

    void reset() { selected = -1; }

    void start() {
        int colors = new int[]{4, 7, 9}[level];
        do {
            List<Integer> units = new ArrayList<>();
            for (int i = 0; i < colors * 4; i++) units.add(i / 4);
            Collections.shuffle(units, random);
            tubes = new int[colors + 2][4];
            for (int[] t : tubes) Arrays.fill(t, -1);
            for (int i = 0; i < units.size(); i++) tubes[i / 4][i % 4] = units.get(i);
        } while (solved(tubes) || !solvable(copy(tubes), new HashSet<>(), new int[]{200000}));
    }

    static int[][] copy(int[][] a) {
        int[][] b = new int[a.length][];
        for (int i = 0; i < a.length; i++) b[i] = a[i].clone();
        return b;
    }

    static int height(int[] t) {
        int n = 0;
        while (n < 4 && t[n] >= 0) n++;
        return n;
    }

    static boolean pour(int[][] t, int a, int b) {
        int from = height(t[a]), to = height(t[b]);
        if (a == b || from == 0 || to == 4) return false;
        int color = t[a][from - 1];
        if (to > 0 && t[b][to - 1] != color) return false;
        while (from > 0 && to < 4 && t[a][from - 1] == color) {
            t[b][to++] = color;
            t[a][--from] = -1;
        }
        return true;
    }

    static boolean solved(int[][] t) {
        for (int[] tube : t) {
            if (tube[0] >= 0 && (tube[3] != tube[0] || tube[1] != tube[0] || tube[2] != tube[0])) return false;
        }
        return true;
    }

    static boolean solvable(int[][] t, Set<String> seen, int[] budget) {
        if (solved(t)) return true;
        String[] keys = new String[t.length];
        for (int i = 0; i < t.length; i++) keys[i] = Arrays.toString(t[i]);
        Arrays.sort(keys);
        if (budget[0]-- <= 0 || !seen.add(String.join("", keys))) return false;
        for (int a = 0; a < t.length; a++) {
            for (int b = 0; b < t.length; b++) {
                int[][] next = copy(t);
                if (pour(next, a, b) && solvable(next, seen, budget)) return true;
            }
        }
        return false;
    }

    private float[] box(int i, float w, float h) {
        int per = (tubes.length + 1) / 2, row = i / per;
        float cw = w / per, ch = h / 2, tw = Math.min(cw * .6f, ch * .2f);
        int inRow = row == 0 ? per : tubes.length - per;
        float shift = (per - inRow) * cw / 2;
        return new float[]{shift + (i % per) * cw + (cw - tw) / 2, row * ch + ch * .12f, tw, Math.min(ch * .76f, tw * 4.4f)};
    }

    transient int source = -1, target = -1, moved;

    void tap(float x, float y, float w, float h) {
        if (over) return;
        for (int i = 0; i < tubes.length; i++) {
            float[] b = box(i, w, h);
            if (x < b[0] - b[2] * .3f || x > b[0] + b[2] * 1.3f || y < b[1] - b[2] || y > b[1] + b[3] + b[2] * .5f) continue;
            int before = height(tubes[i]);
            if (selected >= 0 && pour(tubes, selected, i)) {
                source = selected;
                target = i;
                moved = height(tubes[i]) - before;
                animate(320);
                selected = -1;
                if (solved(tubes)) win();
            } else selected = selected == i || height(tubes[i]) == 0 ? -1 : i;
            return;
        }
    }

    String status() { return won ? "Sorted!" : "Sort each color into its own tube"; }

    String help() { return "Tap a tube, then another to pour. You can pour onto the same color or into an empty tube. If you get stuck, Undo or start a new game."; }

    void draw(Pen p, float w, float h) {
        for (int i = 0; i < tubes.length; i++) {
            float[] b = box(i, w, h);
            float y = b[1] - (i == selected ? b[2] * .4f : 0), unit = b[3] / 4.2f;
            p.rect(b[0], y, b[2], b[3], b[2] * .3f, p.surface());
            for (int k = 0; k < height(tubes[i]); k++) {
                float left = b[0] + 4, top = y + b[3] - (k + 1) * unit - 3;
                if (t < 1 && i == target && k >= height(tubes[i]) - moved) {
                    float[] from = box(source, w, h);
                    left += (from[0] + 4 - left) * (1 - ease());
                    top += (from[1] + from[3] - (k + 1) * unit - 3 - top) * (1 - ease())
                            - (float) Math.sin(Math.PI * ease()) * unit * 1.5f;
                }
                if (k == 0) {
                    p.rect(left, top, b[2] - 8, unit, b[2] * .24f, PALETTE[tubes[i][k]]);
                    p.rect(left, top, b[2] - 8, unit / 2, 0, PALETTE[tubes[i][k]]);
                } else p.rect(left, top, b[2] - 8, unit + .5f, 0, PALETTE[tubes[i][k]]);
            }
            p.frame(b[0], y, b[2], b[3], b[2] * .3f, 3, i == selected ? p.accent() : p.muted());
        }
    }
}
