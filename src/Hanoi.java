package com.butterflugel.gamepack;

import java.util.*;

final class Hanoi extends Game {
    ArrayList<ArrayList<Integer>> pegs = new ArrayList<>();
    int disks, moves;
    transient int selected = -1;
    private transient int source = -1, target = -1, tipFrom = -1, tipTo = -1;

    void reset() { selected = source = target = tipFrom = tipTo = -1; }

    void start() {
        disks = Math.min(9, new int[]{3, 5, 7}[level] + (stage - 1) / 3);
        for (int i = 0; i < 3; i++) pegs.add(new ArrayList<>());
        for (int d = disks; d > 0; d--) pegs.get(0).add(d);
    }

    void shift(int a, int b) {
        if (over || a == b || pegs.get(a).isEmpty()) return;
        ArrayList<Integer> from = pegs.get(a), to = pegs.get(b);
        int disk = from.get(from.size() - 1);
        if (!to.isEmpty() && to.get(to.size() - 1) < disk) return;
        from.remove(from.size() - 1);
        to.add(disk);
        moves++;
        tipFrom = tipTo = -1;
        source = a;
        target = b;
        animate(320);
        if (pegs.get(2).size() == disks) win();
    }

    private int peg(float x, float w) { return Math.max(0, Math.min(2, (int) (x / (w / 3)))); }

    void tap(float x, float y, float w, float h) {
        int at = peg(x, w);
        if (selected < 0) {
            if (!pegs.get(at).isEmpty()) selected = at;
            return;
        }
        shift(selected, at);
        selected = -1;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        shift(peg(x1, w), peg(x2, w));
        selected = -1;
    }

    String status() { return (won ? "Solved! " : "") + "Moves " + moves + " · Best possible " + ((1 << disks) - 1); }

    String help() { return "Move the whole stack to the right peg, one disk at a time. A larger disk can never rest on a smaller one. Tap two pegs, or drag from one to another."; }

    boolean hintable() { return true; }

    private int where(int disk) {
        for (int i = 0; i < 3; i++) if (pegs.get(i).contains(disk)) return i;
        return 0;
    }

    private boolean plan(int disk, int goal) {
        if (disk == 0) return false;
        int at = where(disk);
        if (at == goal) return plan(disk - 1, goal);
        if (plan(disk - 1, 3 - at - goal)) return true;
        tipFrom = at;
        tipTo = goal;
        return true;
    }

    boolean hint() {
        if (!plan(disks, 2)) return false;
        selected = tipFrom;
        return true;
    }

    void draw(Pen p, float w, float h) {
        float lane = w / 3, tall = Math.min(h * .065f, lane * .3f), floor = h * .8f, rise = tall * (disks + 1.5f);
        p.rect(8, floor, w - 16, tall * .4f, tall * .2f, p.muted());
        for (int i = 0; i < 3; i++) {
            p.rect(i * lane + lane / 2 - 5, floor - rise, 10, rise, 5, i == selected ? p.accent() : i == tipTo ? 0xFFF08C00 : p.line());
        }
        for (int i = 0; i < 3; i++) {
            ArrayList<Integer> peg = pegs.get(i);
            for (int k = 0; k < peg.size(); k++) {
                int disk = peg.get(k);
                float x = i * lane + lane / 2, y = floor - (k + 1) * tall;
                if (i == selected && k == peg.size() - 1) y -= tall * .6f;
                if (t < 1 && i == target && k == peg.size() - 1) {
                    float sx = source * lane + lane / 2, sy = floor - (pegs.get(source).size() + 1) * tall;
                    float lift = floor - rise - tall * 1.5f;
                    if (t < .33f) {
                        x = sx;
                        y = sy + (lift - sy) * t * 3;
                    } else if (t < .66f) {
                        x = sx + (x - sx) * (t - .33f) * 3;
                        y = lift;
                    } else y = lift + (y - lift) * Math.min(1, (t - .66f) * 3);
                }
                float wide = lane * (.28f + .66f * disk / disks);
                p.rect(x - wide / 2, y + 1, wide, tall - 2, tall * .45f, PALETTE[(disk - 1) % 10]);
            }
        }
    }
}
