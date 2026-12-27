package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Run extends Game {
    int lane, passed, gap;
    float shown, roll;
    ArrayList<float[]> blocks = new ArrayList<>();

    void start() { gap = 60; }

    boolean endless() { return true; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    boolean instant() { return true; }

    int tickMillis() { return 16; }

    int score() { return passed; }

    void tap(float x, float y, float w, float h) { if (!over) lane = 1 - lane; }

    void tick() {
        if (over) return;
        float speed = Math.min(3f, new float[]{.9f, 1.2f, 1.55f}[level] + passed * .012f);
        roll += speed;
        shown += (lane - shown) * .3f;
        if (--gap <= 0) {
            blocks.add(new float[]{random.nextInt(2), -12, 0});
            gap = (int) ((new float[]{62, 52, 44}[level] + random.nextInt(30)) / speed);
        }
        for (int i = blocks.size() - 1; i >= 0; i--) {
            float[] b = blocks.get(i);
            b[1] += speed;
            if (Math.abs(b[1] + 5 - 118) < 9 && Math.abs(b[0] - shown) < .55f) over = true;
            if (b[2] == 0 && b[1] > 126) {
                b[2] = 1;
                passed++;
            }
            if (b[1] > 150) blocks.remove(i);
        }
    }

    String status() { return (over ? "Crashed · " : "Tap to change lanes · ") + "Passed " + passed; }

    String help() { return "The ball rolls on its own. Tap anywhere to switch lanes and dodge the blocks. It gets faster the further you go."; }

    void draw(Pen p, float w, float h) {
        float u = Math.min(w / 100, h / 140), x = (w - u * 100) / 2, y = (h - u * 140) / 2;
        p.rect(x + u * 14, y, u * 72, u * 140, u * 3, p.surface());
        for (int i = -1; i < 8; i++) p.rect(x + u * 49.3f, y + u * Math.max(0, i * 20 + roll % 20), u * 1.4f, u * 10, u * .7f, p.line());
        for (float[] b : blocks) {
            if (b[1] < 0 || b[1] > 130) continue;
            p.rect(x + u * (20 + b[0] * 36), y + u * b[1], u * 24, u * 10, u * 2.5f, p.danger());
        }
        float bx = x + u * (32 + shown * 36), by = y + u * 118;
        p.circle(bx + u, by + u * 1.5f, u * 7, 0x55000000);
        p.circle(bx, by, u * 7, p.accent());
        double a = roll * .14;
        p.circle(bx, by + (float) Math.sin(a) * u * 4, u * (1 + (float) Math.abs(Math.cos(a))), 0xAAFFFFFF);
    }
}
