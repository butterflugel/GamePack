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

    private void deal(int start) {
        for (int attempt = 0; ; attempt++) {
            if (attempt > 0 && attempt % 1500 == 0) count--;
            mine = new boolean[cols * rows];
            for (int left = count; left > 0; ) {
                int j = random.nextInt(mine.length);
                if (!mine[j] && !near(start, j)) {
                    mine[j] = true;
                    left--;
                }
            }
            if (logical(start)) return;
        }
    }

    boolean logical(int start) {
        int size = cols * rows;
        int[][] around = new int[size][];
        for (int i = 0; i < size; i++) {
            java.util.ArrayList<Integer> list = new java.util.ArrayList<>();
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int r = i / cols + dr, c = i % cols + dc;
                    if ((dr != 0 || dc != 0) && r >= 0 && c >= 0 && r < rows && c < cols) list.add(r * cols + c);
                }
            }
            around[i] = new int[list.size()];
            for (int k = 0; k < list.size(); k++) around[i][k] = list.get(k);
        }
        int[] known = new int[size];
        known[start] = 1;
        boolean changed = true;
        while (changed) {
            changed = false;
            java.util.ArrayList<java.util.BitSet> groups = new java.util.ArrayList<>();
            java.util.ArrayList<Integer> needs = new java.util.ArrayList<>();
            for (int i = 0; i < size; i++) {
                if (known[i] != 1) continue;
                java.util.BitSet unknown = new java.util.BitSet();
                int need = 0;
                for (int j : around[i]) {
                    if (mine[j]) need++;
                    if (known[j] == 2) need--;
                    if (known[j] == 0) unknown.set(j);
                }
                if (unknown.isEmpty()) continue;
                groups.add(unknown);
                needs.add(need);
            }
            java.util.BitSet rest = new java.util.BitSet();
            int left = count;
            for (int i = 0; i < size; i++) {
                if (known[i] == 0) rest.set(i);
                if (known[i] == 2) left--;
            }
            if (rest.isEmpty()) break;
            groups.add(rest);
            needs.add(left);
            for (int a = 0; a < groups.size() && !changed; a++) {
                changed = settle(known, groups.get(a), needs.get(a));
                for (int b = 0; b < groups.size() && !changed; b++) {
                    java.util.BitSet more = (java.util.BitSet) groups.get(b).clone();
                    more.andNot(groups.get(a));
                    if (a == b || more.cardinality() != groups.get(b).cardinality() - groups.get(a).cardinality()) continue;
                    changed = settle(known, more, needs.get(b) - needs.get(a));
                }
            }
        }
        for (int i = 0; i < size; i++) if (!mine[i] && known[i] != 1) return false;
        return true;
    }

    private boolean settle(int[] known, java.util.BitSet cells, int need) {
        if (cells.isEmpty() || need != 0 && need != cells.cardinality()) return false;
        for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1)) known[i] = need == 0 ? 1 : 2;
        return true;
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
            deal(i);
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

    String help() { return "Open every square without a mine. A number counts the mines touching that square. Long-press to do the opposite of the selected tool. Hitting three mines loses the level. Every board can be solved by logic alone."; }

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
