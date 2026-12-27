package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Echo extends Game {
    private static final int[] DIM = {0xFF8A2A2A, 0xFF1B5A8A, 0xFF256B33, 0xFF9A6A00, 0xFF5E2A75, 0xFF0A5E6B};
    private static final int[] LIT = {0xFFFF6B6B, 0xFF4DABF7, 0xFF51CF66, 0xFFFFD43B, 0xFFCC5DE8, 0xFF22D3EE};
    ArrayList<Integer> sequence = new ArrayList<>();
    int at, shown, clock, lit = -1;
    boolean showing;

    private int pads() { return level == 2 ? 6 : 4; }

    void start() {
        sequence.add(random.nextInt(pads()));
        replay();
    }

    private void replay() {
        showing = true;
        shown = 0;
        clock = -18;
        at = 0;
    }

    boolean endless() { return true; }

    boolean undoable() { return false; }

    int tickMillis() { return 60; }

    int score() { return sequence.size() - 1; }

    void tick() {
        if (over) return;
        clock++;
        if (!showing) {
            if (clock > 4) lit = -1;
            return;
        }
        int on = new int[]{9, 7, 5}[level];
        if (clock < 0) {
            if (clock >= -10) lit = -1;
            return;
        }
        if (clock == 0) {
            lit = sequence.get(shown);
            tone = lit;
        } else if (clock == on) lit = -1;
        else if (clock > on + 2) {
            clock = -1;
            if (++shown == sequence.size()) showing = false;
        }
    }

    private Grid grid(float w, float h) { return new Grid(w, h, 2, pads() / 2); }

    void tap(float x, float y, float w, float h) {
        int pad = grid(w, h).at(x, y);
        if (over || showing || pad < 0) return;
        lit = pad;
        tone = pad;
        clock = 0;
        if (pad != sequence.get(at)) {
            if (!strike()) replay();
            return;
        }
        if (++at == sequence.size()) {
            sequence.add(random.nextInt(pads()));
            replay();
        }
    }

    boolean hintable() { return true; }

    boolean hint() {
        if (showing) return false;
        replay();
        return true;
    }

    String status() { return (over ? "Game over" : hearts() + (showing ? " · Watch" : " · Your turn")) + " · Length " + score(); }

    String help() { return "Watch the pads light up, then tap them in the same order. The sequence grows each round. You have three mistakes."; }

    void draw(Pen p, float w, float h) {
        Grid g = grid(w, h);
        float s = g.cell;
        for (int i = 0; i < pads(); i++) {
            float pad = i == lit ? 6 : 12;
            p.rect(g.x(i % 2) + pad, g.y(i / 2) + pad, s - pad * 2, s - pad * 2, s * .18f, i == lit ? LIT[i] : DIM[i]);
        }
    }
}
