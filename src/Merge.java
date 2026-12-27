package com.butterflugel.gamepack;

import java.util.*;

final class Merge extends Game {
    int cols, rows, points;
    int[] cells;
    private transient ArrayList<Integer> chain, advice;
    private transient int[] fall;
    private transient boolean pressed;

    void reset() {
        chain = advice = null;
        pressed = false;
    }

    void start() {
        cols = new int[]{5, 6, 7}[level];
        rows = new int[]{6, 8, 9}[level];
        cells = new int[cols * rows];
        do {
            for (int i = 0; i < cells.length; i++) cells[i] = drop();
        } while (find() == null);
    }

    private int drop() { return 2 << random.nextInt(new int[]{3, 4, 5}[level]); }

    boolean endless() { return true; }

    int score() { return points; }

    private boolean beside(int a, int b) { return a != b && Math.abs(a / cols - b / cols) <= 1 && Math.abs(a % cols - b % cols) <= 1; }

    private ArrayList<Integer> find() {
        for (int a = 0; a < cells.length; a++) {
            for (int b = 0; b < cells.length; b++) {
                if (beside(a, b) && cells[a] == cells[b]) return new ArrayList<>(Arrays.asList(a, b));
            }
        }
        return null;
    }

    void merge(List<Integer> picked) {
        if (over || picked.size() < 2) return;
        int last = picked.get(picked.size() - 1), value = cells[last];
        points += value * picked.size();
        cells[last] = value << (31 - Integer.numberOfLeadingZeros(picked.size()));
        for (int i : picked) if (i != last) cells[i] = 0;
        fall = new int[cells.length];
        for (int c = 0; c < cols; c++) {
            int to = rows - 1;
            for (int r = rows - 1; r >= 0; r--) {
                if (cells[r * cols + c] == 0) continue;
                cells[to * cols + c] = cells[r * cols + c];
                fall[to * cols + c] = to - r;
                to--;
            }
            for (int gap = to + 1; to >= 0; to--) {
                cells[to * cols + c] = drop();
                fall[to * cols + c] = gap;
            }
        }
        advice = null;
        animate(320);
        if (find() == null) over = true;
    }

    void move(float x, float y, float w, float h) {
        if (over) return;
        Grid g = new Grid(w, h, cols, rows);
        int at = g.at(x, y);
        if (!pressed) {
            pressed = true;
            chain = new ArrayList<>();
            if (at >= 0) chain.add(at);
            return;
        }
        if (at < 0 || chain.isEmpty()) return;
        if (Math.hypot(x - g.x(at % cols) - g.cell / 2, y - g.y(at / cols) - g.cell / 2) > g.cell * .42f) return;
        if (chain.size() > 1 && chain.get(chain.size() - 2) == at) chain.remove(chain.size() - 1);
        else if (!chain.contains(at) && beside(chain.get(chain.size() - 1), at) && cells[at] == cells[chain.get(0)]) chain.add(at);
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (chain != null) merge(chain);
        chain = null;
    }

    void release() {
        pressed = false;
        chain = null;
    }

    boolean hintable() { return true; }

    boolean hint() {
        advice = find();
        return advice != null;
    }

    String status() { return (over ? "No moves left · " : "") + "Score " + points; }

    String help() { return "Drag across touching blocks with the same number, in any direction. They merge into the last one; longer chains make bigger numbers. New blocks fall from above."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, cols, rows);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * cols, s * rows, s * .15f, p.surface());
        for (int i = 0; i < cells.length; i++) {
            float x = g.x(i % cols), y = g.y(i / cols);
            if (t < 1 && fall != null) y -= fall[i] * s * (1 - ease());
            if (y < g.y(0) - s / 2) continue;
            boolean picked = chain != null && chain.contains(i), advised = advice != null && advice.contains(i);
            float pad = picked ? 1 : 4;
            int rank = Integer.numberOfTrailingZeros(cells[i]);
            p.rect(x + pad, y + pad, s - pad * 2, s - pad * 2, s * .18f, PALETTE[(rank - 1) % PALETTE.length]);
            if (picked || advised) p.frame(x + pad, y + pad, s - pad * 2, s - pad * 2, s * .18f, 7, advised ? 0xFFFFE066 : 0xFFFFFFFF);
            String label = cells[i] >= 10000 ? cells[i] / 1024 + "K" : "" + cells[i];
            p.write(label, x + s / 2, y + s / 2, s * (label.length() < 3 ? .42f : .32f), 0xFFFFFFFF);
        }
        if (chain != null) {
            for (int k = 1; k < chain.size(); k++) {
                int a = chain.get(k - 1), b = chain.get(k);
                p.line(g.x(a % cols) + s / 2, g.y(a / cols) + s / 2, g.x(b % cols) + s / 2, g.y(b / cols) + s / 2, s * .1f, 0xCCFFFFFF);
            }
        }
    }
}
