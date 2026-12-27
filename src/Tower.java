package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Tower extends Game {
    ArrayList<float[]> blocks = new ArrayList<>();
    float x, width = 44;
    int dir = 1;

    void start() {
        width = new float[]{48, 40, 32}[level];
        blocks.add(new float[]{50 - width / 2, width});
    }

    private int goal() { return new int[]{10, 16, 24}[level]; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    boolean instant() { return true; }

    int tickMillis() { return 16; }

    void tick() {
        if (over) return;
        float speed = new float[]{.8f, 1.1f, 1.45f}[level] + blocks.size() * .025f;
        x += speed * dir;
        if (x + width >= 100) { x = 100 - width; dir = -1; }
        if (x <= 0) { x = 0; dir = 1; }
    }

    void tap(float px, float py, float w, float h) {
        if (over) return;
        float[] top = blocks.get(blocks.size() - 1);
        float from = Math.max(x, top[0]), to = Math.min(x + width, top[0] + top[1]);
        if (to - from <= .5f) {
            over = true;
            return;
        }
        if (Math.abs(x - top[0]) < 1.2f) {
            from = top[0];
            to = from + top[1];
        }
        width = to - from;
        blocks.add(new float[]{from, width});
        x = blocks.size() % 2 == 0 ? 0 : 100 - width;
        dir = x == 0 ? 1 : -1;
        if (blocks.size() > goal()) win();
    }

    String status() { return (won ? "Tower complete! " : over ? "Missed. " : "Tap to drop · ") + "Floors " + (blocks.size() - 1) + " / " + goal(); }

    String help() { return "Tap to drop the moving block onto the tower. Overhanging parts are cut off. Reach the target height."; }

    void draw(Pen p, float w, float h) {
        float u = Math.min(w / 100, h / 140), left = (w - u * 100) / 2, tall = u * 8;
        float base = h - tall, shift = Math.max(0, blocks.size() + 3 - h / tall) * tall;
        for (int i = 0; i < blocks.size(); i++) {
            float[] b = blocks.get(i);
            float y = base - i * tall + shift;
            if (y < h) p.rect(left + u * b[0], y, u * b[1], tall - 2, u, PALETTE[i % 10]);
        }
        if (!over) p.rect(left + u * x, base - blocks.size() * tall + shift, u * width, tall - 2, u, PALETTE[blocks.size() % 10]);
    }
}
