package com.butterflugel.gamepack;

import java.util.*;

final class Numbers extends Game {
    ArrayList<Integer> cells = new ArrayList<>();
    int adds;
    transient int selected = -1, hintA = -1, hintB = -1;
    transient float scroll, dragY = -1;
    private transient ArrayList<Integer> old;
    private transient int lineA, lineB;

    void reset() {
        selected = hintA = hintB = -1;
        dragY = -1;
    }

    void start() {
        for (int i = 0; i < new int[]{45, 63, 81}[level]; i++) cells.add(1 + random.nextInt(9));
        adds = new int[]{6, 5, 4}[level];
    }

    boolean pairs(int a, int b) {
        if (a == b) return false;
        int low = Math.min(a, b), high = Math.max(a, b), x = cells.get(low), y = cells.get(high);
        if (x == 0 || y == 0 || x != y && x + y != 10) return false;
        int rows = high / 9 - low / 9, cols = high % 9 - low % 9;
        if (clear(low, high, 1)) return true;
        if (cols == 0 && clear(low, high, 9)) return true;
        if (rows > 0 && rows == cols && clear(low, high, 10)) return true;
        return rows > 0 && rows == -cols && clear(low, high, 8);
    }

    private boolean clear(int low, int high, int step) {
        for (int i = low + step; i < high; i += step) if (cells.get(i) != 0) return false;
        return true;
    }

    int[] find() {
        for (int i = 0; i < cells.size(); i++) {
            if (cells.get(i) == 0) continue;
            for (int j = i + 1; j < cells.size(); j++) if (pairs(i, j)) return new int[]{i, j};
        }
        return null;
    }

    private void remove(int a, int b) {
        old = new ArrayList<>(cells);
        lineA = a;
        lineB = b;
        animate(200);
        cells.set(a, 0);
        cells.set(b, 0);
        for (int row = (cells.size() - 1) / 9; row >= 0; row--) {
            int end = Math.min(cells.size(), row * 9 + 9);
            boolean empty = true;
            for (int i = row * 9; i < end; i++) empty &= cells.get(i) == 0;
            if (empty) cells.subList(row * 9, end).clear();
        }
        if (cells.isEmpty()) win();
    }

    private void judge() {
        if (!over && !enabled(0) && find() == null) over = true;
    }

    String[] actions() { return new String[]{"Add numbers (" + adds + ")"}; }

    private int rows() { return new int[]{3, 6, 9}[level]; }

    boolean hintable() { return true; }

    boolean hint() {
        int[] found = find();
        if (found == null) return false;
        hintA = found[0];
        hintB = found[1];
        scroll = found[0] / 9 - 2;
        return true;
    }

    boolean enabled(int a) { return adds > 0 && cells.size() + rows() * 9 <= 450; }

    void action(int a) {
        if (over || !enabled(0)) return;
        adds--;
        append();
        selected = -1;
        judge();
    }

    private void append() {
        List<Integer> rest = new ArrayList<>(cells);
        rest.removeIf(v -> v == 0);
        int total = rows() * 9, last = rest.get(rest.size() - 1);
        Collections.shuffle(rest, random);
        cells.add(partner(last));
        for (int i = 1; i < total; i++) {
            cells.add(i <= rest.size() ? partner(rest.get(i - 1)) : i % 2 == 0 ? partner(cells.get(cells.size() - 1)) : 1 + random.nextInt(9));
        }
    }

    private int partner(int v) { return v == 5 || random.nextInt(3) == 0 ? v : 10 - v; }

    void tap(float x, float y, float w, float h) {
        float s = w / 9;
        int at = (int) (y / s + scroll) * 9 + (int) (x / s);
        if (at < 0 || at >= cells.size() || cells.get(at) == 0) selected = -1;
        if (over || t < 1 && old != null || at < 0 || at >= cells.size() || cells.get(at) == 0) return;
        hintA = hintB = -1;
        if (selected >= 0 && selected < cells.size() && pairs(selected, at)) {
            remove(selected, at);
            selected = -1;
            judge();
        } else if (selected >= 0 && selected != at && selected < cells.size()) {
            shake(selected, at);
            old = null;
            selected = -1;
        } else selected = selected == at ? -1 : at;
    }

    void move(float x, float y, float w, float h) {
        float s = w / 9;
        if (dragY >= 0) scroll += (dragY - y) / s;
        scroll = Math.max(0, Math.min(scroll, (cells.size() + 8) / 9 - h / s + 1));
        dragY = y;
    }

    void release() { dragY = -1; }

    String status() { return won ? "All cleared!" : over ? "No moves left" : "Match equal numbers or pairs making 10"; }

    String help() { return "Cross out two numbers that are equal or add to 10. They must be neighbors in a row, column or diagonal, or follow each other in reading order, with only cleared cells between. Add numbers puts several new rows at the end. Drag to scroll."; }

    void draw(Pen p, float w, float h) {
        float s = w / 9;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, (cells.size() + 8) / 9 - h / s + 1)));
        boolean leaving = t < 1 && old != null;
        List<Integer> list = leaving ? old : cells;
        for (int i = 0; i < list.size(); i++) {
            float x = i % 9 * s + wobble(i, s), y = (i / 9 - scroll) * s;
            if (y < -.5f || y > h - s * .5f) continue;
            boolean marked = leaving && (i == lineA || i == lineB);
            int color = i == selected || marked ? p.accent() : i == hintA || i == hintB ? 0xFFF08C00 : p.surface();
            float shrink = marked && t > .5f ? (t - .5f) * s : 0;
            p.rect(x + 2 + shrink, y + 2 + shrink, s - 4 - shrink * 2, s - 4 - shrink * 2, s * .16f, color);
            int v = list.get(i);
            if (v != 0 && shrink == 0) p.write("" + v, x + s / 2, y + s / 2, s * .55f, i == selected || marked ? 0xFFFFFFFF : p.text());
        }
        if (leaving) {
            float reach = Math.min(1, t * 4);
            float ax = (lineA % 9 + .5f) * s, ay = (lineA / 9 - scroll + .5f) * s;
            float bx = (lineB % 9 + .5f) * s, by = (lineB / 9 - scroll + .5f) * s;
            p.line(ax, ay, ax + (bx - ax) * reach, ay + (by - ay) * reach, s * .12f, 0xFFF08C00);
        }
    }
}
