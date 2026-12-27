package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Flappy extends Game {
    float bird = 70, speed;
    int passed;
    boolean flying;
    ArrayList<float[]> pipes = new ArrayList<>();

    void start() {
        for (int i = 0; i < 3; i++) pipes.add(new float[]{130 + i * 55, gapAt(), 0});
    }

    private float gapAt() { return 35 + random.nextInt(75); }

    private float gap() { return new float[]{48, 40, 34}[level]; }

    private int goal() { return new int[]{10, 20, 30}[level]; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    boolean instant() { return true; }

    int tickMillis() { return 16; }

    void tap(float x, float y, float w, float h) {
        if (over) return;
        flying = true;
        speed = -1.9f;
    }

    void tick() {
        if (over || !flying) return;
        speed = Math.min(2.6f, speed + .11f);
        bird += speed;
        float pace = new float[]{.65f, .85f, 1.05f}[level];
        for (float[] pipe : pipes) {
            pipe[0] -= pace;
            if (pipe[2] == 0 && pipe[0] + 14 < 27) {
                pipe[2] = 1;
                passed++;
            }
            boolean within = pipe[0] < 33 && pipe[0] + 14 > 27;
            if (within && (bird - 3 < pipe[1] - gap() / 2 || bird + 3 > pipe[1] + gap() / 2)) over = true;
        }
        if (pipes.get(0)[0] < -16) {
            float[] pipe = pipes.remove(0);
            pipe[0] = pipes.get(pipes.size() - 1)[0] + 55;
            pipe[1] = gapAt();
            pipe[2] = 0;
            pipes.add(pipe);
        }
        if (bird > 147 || bird < 0) over = true;
        if (!over && passed >= goal()) win();
    }

    String status() { return (won ? "Made it! " : over ? "Crashed. " : flying ? "" : "Tap to flap · ") + "Gates " + passed + " / " + goal(); }

    String help() { return "Tap to flap and fly through the gaps without touching anything. Pass the target number of gates to finish the level."; }

    void draw(Pen p, float w, float h) {
        float u = Math.min(w / 100, h / 150), x = (w - u * 100) / 2, y = (h - u * 150) / 2;
        p.rect(x, y, u * 100, u * 150, u * 3, 0xFF74C0FC);
        for (float[] pipe : pipes) {
            float from = Math.max(0, pipe[0]), to = Math.min(100, pipe[0] + 14);
            if (to <= from) continue;
            float upper = pipe[1] - gap() / 2, lower = pipe[1] + gap() / 2;
            p.rect(x + u * from, y, u * (to - from), u * upper, 0, 0xFF2F9E44);
            p.rect(x + u * from, y + u * lower, u * (to - from), u * (150 - lower), 0, 0xFF2F9E44);
            p.rect(x + u * from, y + u * (upper - 4), u * (to - from), u * 4, u, 0xFF237032);
            p.rect(x + u * from, y + u * lower, u * (to - from), u * 4, u, 0xFF237032);
        }
        float by = y + u * Math.max(3, Math.min(147, bird)), bx = x + u * 30;
        p.circle(bx, by, u * 4, 0xFFFFD43B);
        p.circle(bx + u * 1.6f, by - u * 1.4f, u * 1.3f, 0xFFFFFFFF);
        p.circle(bx + u * 2f, by - u * 1.4f, u * .6f, 0xFF111111);
        p.poly(0xFFF08C00, bx + u * 3, by, bx + u * 7, by + u, bx + u * 3, by + u * 2.4f);
    }
}
