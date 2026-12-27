package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Bowling extends Game {
    float bx = 50, by = 140, vx, vy, curve;
    int frame = 1, ball = 1, points, age;
    boolean rolling;
    ArrayList<Integer> rolls = new ArrayList<>();
    final float[][] pins = new float[10][5];

    void start() { rack(); }

    private void rack() {
        int at = 0;
        for (int r = 0; r < 4; r++) {
            for (int k = 0; k <= r; k++, at++) pins[at] = new float[]{50 + (k - r / 2f) * 11, 38 - r * 8, 0, 0, 1};
        }
    }

    boolean endless() { return true; }

    boolean undoable() { return false; }

    int tickMillis() { return 16; }

    int score() { return points; }

    private float[] field(float w, float h) {
        float unit = Math.min(w / 100, h / 160);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 160) / 2};
    }

    void move(float x, float y, float w, float h) {
        float[] f = field(w, h);
        if (!rolling && !over && y > f[2] + f[0] * 125) bx = Math.max(20, Math.min(80, (x - f[1]) / f[0]));
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        float[] f = field(w, h);
        float dx = x2 - x1, dy = y2 - y1;
        if (rolling || over || dy > -f[0] * 15) return;
        bx = Math.max(20, Math.min(80, (x1 - f[1]) / f[0]));
        float length = (float) Math.hypot(dx, dy);
        vx = dx / length * 2.4f;
        vy = dy / length * 2.4f;
        curve = (random.nextFloat() - .5f) * new float[]{.002f, .007f, .014f}[level];
        rolling = true;
        age = 0;
    }

    void tick() {
        if (!rolling || over) return;
        age++;
        for (int step = 0; step < 4; step++) {
            vx += curve / 4;
            bx += vx / 4;
            by += vy / 4;
            boolean gutter = bx < 16 || bx > 84;
            if (gutter) {
                bx = bx < 16 ? 13 : 87;
                vx = 0;
            }
            for (int i = 0; i < 10; i++) {
                float[] a = pins[i];
                if (!gutter && a[4] == 1) hit(a, bx, by, 8);
                a[0] += a[2] / 4;
                a[1] += a[3] / 4;
                for (int j = 0; j < 10; j++) {
                    float[] b = pins[j];
                    if (i == j || b[4] != 1 || Math.abs(a[2]) + Math.abs(a[3]) < .1f) continue;
                    float dx = b[0] - a[0], dy = b[1] - a[1], d = (float) Math.hypot(dx, dy);
                    if (d < 7 && d > 0) {
                        b[2] += dx / d * .7f;
                        b[3] += dy / d * .7f;
                        a[2] *= .7f;
                        a[3] *= .7f;
                        b[4] = .5f;
                    }
                }
            }
        }
        for (float[] a : pins) {
            a[2] *= .95f;
            a[3] *= .95f;
            if (a[4] == .5f && Math.abs(a[2]) + Math.abs(a[3]) < .08f) a[4] = 0;
        }
        if (by < -10 && age > 110 || age > 260) finish();
    }

    private void hit(float[] pin, float x, float y, float reach) {
        float dx = pin[0] - x, dy = pin[1] - y, d = (float) Math.hypot(dx, dy);
        if (d >= reach || d == 0) return;
        pin[2] = dx / d * 1.9f;
        pin[3] = dy / d * 1.5f - .4f;
        pin[4] = .5f;
        vx -= dx / d * .06f;
    }

    private void finish() {
        rolling = false;
        int down = 0;
        for (float[] a : pins) if (a[4] != 1) down++;
        int before = 0;
        for (float[] a : pins) if (a[4] == -1) before++;
        rolls.add(down - before);
        for (float[] a : pins) if (a[4] != 1) a[4] = -1;
        boolean cleared = down == 10;
        bx = 50;
        by = 140;
        points = total();
        if (frame < 10) {
            if (ball == 2 || cleared) {
                frame++;
                ball = 1;
                rack();
            } else ball = 2;
            return;
        }
        int size = rolls.size();
        boolean spare = ball == 2 && cleared;
        boolean extra = ball == 1 && cleared || ball == 2 && (spare || size >= 2 && rolls.get(size - 2) == 10);
        if (ball < 3 && (extra || ball == 1)) {
            ball++;
            if (cleared) rack();
        } else over = true;
    }

    int total() {
        int sum = 0, at = 0;
        for (int f = 0; f < 10 && at < rolls.size(); f++) {
            int first = rolls.get(at), second = at + 1 < rolls.size() ? rolls.get(at + 1) : 0;
            int third = at + 2 < rolls.size() ? rolls.get(at + 2) : 0;
            if (first == 10) {
                sum += 10 + second + third;
                at++;
            } else {
                sum += first + second + (first + second == 10 ? third : 0);
                at += 2;
            }
        }
        return sum;
    }

    String status() { return (over ? "Game complete · " : "Frame " + frame + " · Ball " + ball + " · ") + "Score " + points; }

    String help() { return "Swipe upward from the ball to bowl. Where the swipe starts sets your position and its angle sets the line. Ten frames with standard scoring; harder lanes make the ball drift."; }

    void draw(Pen p, float w, float h) {
        float[] f = field(w, h);
        float u = f[0], x = f[1], y = f[2];
        p.rect(x + u * 9, y, u * 82, u * 160, u * 3, 0xFF343A40);
        p.rect(x + u * 16, y, u * 68, u * 160, 0, 0xFFD9A55B);
        for (int i = 1; i < 8; i++) p.line(x + u * (16 + i * 8.5f), y, x + u * (16 + i * 8.5f), y + u * 160, u * .25f, 0x44000000);
        for (int i = -2; i <= 2; i++) {
            float tip = y + u * (95 + Math.abs(i) * 5);
            p.poly(0xFF8D5524, x + u * (50 + i * 10), tip - u * 3, x + u * (52 + i * 10), tip + u * 3, x + u * (48 + i * 10), tip + u * 3);
        }
        for (float[] a : pins) {
            if (a[4] < 0) continue;
            float px = x + u * a[0], py = y + u * a[1];
            if (a[4] == 1) {
                p.circle(px, py, u * 3.2f, 0xFFF8F9FA);
                p.circle(px, py, u * 1.5f, 0xFFE03131);
                p.circle(px, py, u * .7f, 0xFFF8F9FA);
            } else if (a[4] > 0) p.line(px - a[3] * u * 2, py + a[2] * u * 2, px + a[3] * u * 2, py - a[2] * u * 2, u * 3, 0xFFDEE2E6);
        }
        if (by > 0) {
            float px = x + u * bx, py = y + u * by;
            p.circle(px, py, u * 5, 0xFF1C3D8F);
            float turn = rolling ? age * .4f : 0;
            p.circle(px - u * 1.3f, py + (float) Math.cos(turn) * u * 2.4f, u * .7f, 0xFF0B1021);
            p.circle(px + u * 1.3f, py + (float) Math.cos(turn) * u * 2.4f, u * .7f, 0xFF0B1021);
        }
    }
}
