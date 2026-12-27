package com.butterflugel.gamepack;

final class Mines extends Game {
    int cols, rows, count, opened;
    boolean[] mine, open, flag;
    boolean placed;
    transient boolean flagging;
    private transient int[] depth;
    private transient int deepest;

    void start() {
        cols = new int[]{9, 10, 12}[level];
        rows = new int[]{10, 14, 18}[level];
        count = new int[]{12, 25, 45}[level];
        mine = new boolean[cols * rows];
        open = new boolean[cols * rows];
        flag = new boolean[cols * rows];
    }

    private boolean near(int a, int b) {
        return Math.abs(a / cols - b / cols) <= 1 && Math.abs(a % cols - b % cols) <= 1;
    }

    private int around(int i) {
        int n = 0;
        for (int j = 0; j < mine.length; j++) if (j != i && near(i, j) && mine[j]) n++;
        return n;
    }

    private void reveal(int start) {
        depth = new int[mine.length];
        deepest = 1;
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        open[start] = true;
        opened++;
        depth[start] = 1;
        queue.add(start);
        while (!queue.isEmpty()) {
            int i = queue.poll();
            if (mine[i] || around(i) != 0) continue;
            for (int j = 0; j < mine.length; j++) {
                if (!near(i, j) || open[j] || flag[j]) continue;
                open[j] = true;
                opened++;
                depth[j] = depth[i] + 1;
                deepest = Math.max(deepest, depth[j]);
                queue.add(j);
            }
        }
        animate(160 + deepest * 55);
    }

    private void press(float x, float y, float w, float h, boolean mark) {
        int i = new Grid(w, h, cols, rows).at(x, y);
        if (over || i < 0 || open[i]) return;
        if (mark) {
            flag[i] = !flag[i];
            return;
        }
        if (flag[i]) return;
        if (!placed) {
            placed = true;
            for (int left = count; left > 0; ) {
                int j = random.nextInt(mine.length);
                if (!mine[j] && !near(i, j)) {
                    mine[j] = true;
                    left--;
                }
            }
        }
        if (mine[i]) {
            flag[i] = true;
            shake(i);
            strike();
            return;
        }
        reveal(i);
        if (opened == mine.length - count) win();
    }

    void tap(float x, float y, float w, float h) { press(x, y, w, h, flagging); }

    boolean holds() { return true; }

    void hold(float x, float y, float w, float h) { press(x, y, w, h, !flagging); }

    String[] actions() { return new String[]{"Dig", "Flag"}; }

    int selectedAction() { return flagging ? 1 : 0; }

    void action(int a) { flagging = a == 1; }

    boolean undoable() { return false; }

    String status() {
        int flags = 0;
        for (boolean f : flag) if (f) flags++;
        return won ? "Field cleared!" : over ? "Three mines hit" : hearts() + " · Mines left " + (count - flags);
    }

    String help() { return "Open every square without a mine. A number counts the mines touching that square. Long-press to do the opposite of the selected tool. Hitting three mines loses the level."; }

    boolean hintable() { return true; }

    boolean hint() {
        if (!placed) return false;
        for (int i = 0; i < mine.length; i++) {
            if (open[i] || mine[i]) continue;
            flag[i] = false;
            reveal(i);
            if (opened == mine.length - count) win();
            return true;
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, cols, rows);
        float s = g.cell;
        for (int i = 0; i < mine.length; i++) {
            float x = g.x(i % cols) + wobble(i, s), y = g.y(i / cols);
            p.rect(x + 1, y + 1, s - 2, s - 2, s * .15f, open[i] ? p.surface() : p.line());
            if (mine[i] && (over || flag[i] && strikes > 0 && wobble(i, s) != 0)) p.circle(x + s / 2, y + s / 2, s * .25f, p.danger());
            else if (flag[i]) p.poly(p.accent(), x + s * .3f, y + s * .2f, x + s * .75f, y + s * .4f, x + s * .3f, y + s * .6f);
            else if (open[i] && around(i) > 0) p.write("" + around(i), x + s / 2, y + s / 2, s * .55f, PALETTE[(around(i)) % 8]);
            if (t < 1 && depth != null && depth[i] > 0) {
                float gone = Math.max(0, Math.min(1, t * (deepest + 3) - depth[i] + 1) / 1f);
                float side = (s - 2) * (1 - gone);
                if (side > 0) p.rect(x + (s - side) / 2, y + (s - side) / 2, side, side, side * .15f, p.line());
            }
            if (flag[i] && !over) p.line(x + s * .3f, y + s * .2f, x + s * .3f, y + s * .8f, s * .07f, p.text());
        }
    }
}
