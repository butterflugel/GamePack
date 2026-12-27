package com.butterflugel.gamepack;

import java.util.*;

final class Water extends Game {
    int[][] tubes;
    transient int selected = -1;

    void reset() {
        selected = -1;
        advice = null;
    }

    void start() {
        int colors = new int[]{4, 7, 10}[level];
        do {
            List<Integer> units = new ArrayList<>();
            for (int i = 0; i < colors * 4; i++) units.add(i / 4);
            Collections.shuffle(units, random);
            tubes = new int[colors + 2][4];
            for (int[] t : tubes) Arrays.fill(t, -1);
            for (int i = 0; i < units.size(); i++) tubes[i / 4][i % 4] = units.get(i);
        } while (solved(tubes) || !solvable(copy(tubes), new HashSet<>(), new int[]{400000}, new int[2]));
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

    static boolean solvable(int[][] t, Set<String> seen, int[] budget, int[] move) {
        if (solved(t)) return true;
        String[] keys = new String[t.length];
        for (int i = 0; i < t.length; i++) keys[i] = Arrays.toString(t[i]);
        Arrays.sort(keys);
        if (budget[0]-- <= 0 || !seen.add(String.join("", keys))) return false;
        for (int a = 0; a < t.length; a++) {
            for (int b = 0; b < t.length; b++) {
                int[][] next = copy(t);
                if (pour(next, a, b) && solvable(next, seen, budget, move)) {
                    move[0] = a;
                    move[1] = b;
                    return true;
                }
            }
        }
        return false;
    }

    private float[] box(int i, float w, float h) {
        int per = (tubes.length + 1) / 2, row = i / per;
        float cw = w / per, ch = h / 2, tw = Math.min(cw * .7f, ch * .25f);
        int inRow = row == 0 ? per : tubes.length - per;
        float shift = (per - inRow) * cw / 2;
        return new float[]{shift + (i % per) * cw + (cw - tw) / 2, row * ch + ch * .12f, tw, Math.min(ch * .8f, tw * 4.4f)};
    }

    transient int source = -1, target = -1, moved;
    private transient int[] advice;

    void tap(float x, float y, float w, float h) {
        if (over) return;
        for (int i = 0; i < tubes.length; i++) {
            float[] b = box(i, w, h);
            if (x < b[0] - b[2] * .3f || x > b[0] + b[2] * 1.3f || y < b[1] - b[2] || y > b[1] + b[3] + b[2] * .5f) continue;
            int before = height(tubes[i]);
            advice = null;
            if (selected >= 0 && pour(tubes, selected, i)) {
                source = selected;
                target = i;
                moved = height(tubes[i]) - before;
                animate(450);
                selected = -1;
                if (solved(tubes)) win();
            } else selected = selected == i || height(tubes[i]) == 0 ? -1 : i;
            return;
        }
        selected = -1;
    }

    String status() { return won ? "Sorted!" : "Sort each color into its own tube"; }

    String help() { return "Tap a tube, then another to pour. You can pour onto the same color or into an empty tube. If you get stuck, Undo or start a new game."; }

    private void liquid(Pen p, float[] b, float y, float unit, int[] tube, float level) {
        float left = b[0] + 4, width = b[2] - 8, floor = y + b[3] - 3, round = b[2] * .24f;
        for (int k = 0; k < level - .001f; k++) {
            float tall = Math.min(1, level - k) * unit, top = floor - k * unit - tall;
            int color = PALETTE[tube[k]];
            boolean low = k == 0, high = k + 1 >= level - .001f;
            if (!low && !high) p.rect(left, top, width, tall + .5f, 0, color);
            else {
                float r = Math.min(round, tall / 2);
                p.rect(left, top, width, tall, r, color);
                if (!low) p.rect(left, top + tall / 2, width, tall / 2 + .5f, 0, color);
                if (!high) p.rect(left, top, width, tall / 2, 0, color);
            }
        }
    }

    boolean hintable() { return true; }

    boolean hint() {
        int[] move = new int[2];
        if (!solvable(copy(tubes), new HashSet<>(), new int[]{150000}, move)) return false;
        advice = move;
        selected = move[0];
        return true;
    }

    void draw(Pen p, float w, float h) {
        boolean pouring = t < 1 && source >= 0;
        for (int i = 0; i < tubes.length; i++) {
            float[] b = box(i, w, h);
            float y = b[1] - (i == selected ? b[2] * .4f : 0), unit = (b[3] - 6) / 4f;
            p.rect(b[0], y, b[2], b[3], b[2] * .3f, p.surface());
            int[] tube = tubes[i];
            float level = height(tube);
            if (pouring && i == target) level -= moved * (1 - ease());
            if (pouring && i == source) {
                tube = tube.clone();
                int stay = height(tube);
                for (int k = stay; k < stay + moved; k++) tube[k] = tubes[target][height(tubes[target]) - 1];
                level = stay + moved * (1 - ease());
            }
            liquid(p, b, y, unit, tube, level);
            p.frame(b[0], y, b[2], b[3], b[2] * .3f, 3, i == selected ? p.accent() : advice != null && i == advice[1] ? 0xFFF08C00 : p.muted());
        }
        if (!pouring) return;
        float[] a = box(source, w, h), b = box(target, w, h);
        float x1 = a[0] + a[2] / 2, y1 = a[1] - 8, x2 = b[0] + b[2] / 2, y2 = b[1] - 8;
        float cx = (x1 + x2) / 2, cy = Math.min(y1, y2) - a[2] * .8f;
        int color = PALETTE[tubes[target][height(tubes[target]) - 1]];
        float head = Math.min(1, t * 2.5f), tail = Math.max(0, t * 2.5f - 1.5f);
        for (int k = 0; k < 24; k++) {
            float u = tail + (head - tail) * k / 24f, v = tail + (head - tail) * (k + 1) / 24f;
            p.line((1 - u) * (1 - u) * x1 + 2 * (1 - u) * u * cx + u * u * x2, (1 - u) * (1 - u) * y1 + 2 * (1 - u) * u * cy + u * u * y2,
                    (1 - v) * (1 - v) * x1 + 2 * (1 - v) * v * cx + v * v * x2, (1 - v) * (1 - v) * y1 + 2 * (1 - v) * v * cy + v * v * y2,
                    a[2] * .14f, color);
        }
    }
}
