package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Bowling extends Game {
    float bx = 50, by = 140, vx, vy, curve;
    int frame = 1, ball = 1, points, age;
    boolean rolling;
    ArrayList<Integer> rolls = new ArrayList<>();
    final float[][] pins = new float[10][7];
    private final float[] mark = {0, -.5f, .85f};
    private transient boolean holding, throwing;
    private transient float startX, startY, lowY, lineX, lineY;

    void reset() { holding = throwing = false; }

    void start() { rack(); }

    private void rack() {
        int at = 0;
        for (int r = 0; r < 4; r++) {
            for (int k = 0; k <= r; k++, at++) pins[at] = new float[]{50 + (k - r / 2f) * 12, 50 - r * 10.5f, 0, 0, 1, 0, 0};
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

    void press(float x, float y, float w, float h) {
        float[] f = field(w, h);
        holding = !rolling && !over && y > f[2] + f[0] * 90;
        throwing = false;
        startX = x;
        startY = lowY = y;
        if (holding) bx = Math.max(20, Math.min(80, (x - f[1]) / f[0]));
    }

    void move(float x, float y, float w, float h) {
        if (!holding) return;
        float[] f = field(w, h);
        lineX = x;
        lineY = y;
        if (!throwing && lowY - y > f[0] * 7) throwing = true;
        if (!throwing) {
            lowY = Math.max(lowY, y);
            startX = x;
            startY = y;
            bx = Math.max(20, Math.min(80, (x - f[1]) / f[0]));
        }
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        float[] f = field(w, h);
        if (!holding || rolling || over) return;
        float dx = x2 - startX, dy = y2 - startY;
        holding = false;
        if (dy > -f[0] * 12) return;
        float length = (float) Math.hypot(dx, dy);
        vx = dx / length * 2.4f;
        vy = dy / length * 2.4f;
        curve = (random.nextFloat() - .5f) * new float[]{.002f, .007f, .014f}[level];
        rolling = true;
        age = 0;
    }

    void release() { holding = throwing = false; }

    void tick() {
        if (!rolling || over) return;
        age++;
        for (int step = 0; step < 4; step++) {
            vx += curve / 4;
            bx += vx / 4;
            by += vy / 4;
            if (bx < 16 || bx > 84) {
                bx = bx < 16 ? 13 : 87;
                vx = 0;
            }
            Spin.roll(mark, vx / 4, vy / 4, 5);
            for (float[] a : pins) {
                if (a[4] <= 0) continue;
                if (bx > 15 && bx < 85) hit(a, bx, by, 8.2f);
                a[0] += a[2] / 4;
                a[1] += a[3] / 4;
            }
            for (int i = 0; i < 10; i++) {
                for (int j = i + 1; j < 10; j++) {
                    float[] a = pins[i], b = pins[j];
                    if (a[4] <= 0 || b[4] <= 0) continue;
                    float dx = b[0] - a[0], dy = b[1] - a[1], d = (float) Math.hypot(dx, dy);
                    float reach = a[4] == .5f || b[4] == .5f ? 9 : 6.4f;
                    if (d >= reach || d == 0) continue;
                    dx /= d;
                    dy /= d;
                    float push = (a[2] - b[2]) * dx + (a[3] - b[3]) * dy;
                    if (push <= .05f) continue;
                    a[2] -= push * dx * .8f;
                    a[3] -= push * dy * .8f;
                    b[2] += push * dx * .9f;
                    b[3] += push * dy * .9f;
                    if (push > .2f) {
                        topple(a);
                        topple(b);
                    }
                }
            }
        }
        for (float[] a : pins) {
            a[2] *= .94f;
            a[3] *= .94f;
            a[5] += a[6];
            a[6] *= .93f;
        }
        if (by < -10 && age > 120 || age > 260) finish();
    }

    private void topple(float[] pin) {
        if (pin[4] != 1) return;
        pin[4] = .5f;
        pin[5] = (float) Math.atan2(pin[3], pin[2]);
        pin[6] = (random.nextFloat() - .5f) * .35f;
    }

    private void hit(float[] pin, float x, float y, float reach) {
        float dx = pin[0] - x, dy = pin[1] - y, d = (float) Math.hypot(dx, dy);
        if (d >= reach || d == 0) return;
        pin[2] = dx / d * 1.8f;
        pin[3] = dy / d * 1.4f - .5f;
        topple(pin);
        vx -= dx / d * .05f;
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

    String help() { return "Touch near the bottom and slide sideways to place the ball, then flick upward to bowl. Ten frames with standard scoring; harder lanes make the ball drift."; }

    private void pin(Pen p, float x, float y, float dx, float dy, float u) {
        p.sphere(x, y, u * 3.2f, 0xFFF1F3F5);
        p.sphere(x + dx * u * 2.6f, y + dy * u * 2.6f, u * 2.6f, 0xFFF1F3F5);
        p.line(x + dx * u * 3.5f, y + dy * u * 3.5f, x + dx * u * 6.5f, y + dy * u * 6.5f, u * 2.4f, 0xFFF1F3F5);
        p.line(x + dx * u * 4.6f, y + dy * u * 4.6f, x + dx * u * 5.4f, y + dy * u * 5.4f, u * 2.5f, 0xFFE03131);
        p.sphere(x + dx * u * 7.2f, y + dy * u * 7.2f, u * 1.8f, 0xFFF1F3F5);
    }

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
        if (holding && throwing) p.line(x + u * bx, y + u * by, x + u * bx + (lineX - startX), y + u * by + (lineY - startY), u * .7f, 0xAAFFFFFF);
        for (int i = 9; i >= 0; i--) {
            float[] a = pins[i];
            if (a[4] < 0) continue;
            float px = x + u * a[0], py = y + u * a[1];
            if (a[4] == 1) {
                p.circle(px + u * 1.2f, py + u * 1.4f, u * 3.6f, 0x44000000);
                pin(p, px, py + u * 2, 0, -1, u);
            } else if (a[4] > 0) pin(p, px, py, (float) Math.cos(a[5]), (float) Math.sin(a[5]), u);
        }
        if (by > 0) {
            float px = x + u * bx, py = y + u * by, r = u * 5;
            p.circle(px + u * 1.2f, py + u * 1.6f, r, 0x55000000);
            p.sphere(px, py, r, 0xFF2B4FBF);
            float[][] holes = {{0, 0}, {.38f, .1f}, {.14f, .4f}};
            for (float[] hole : holes) {
                float hx = mark[0] + hole[0], hy = mark[1] + hole[1];
                if (mark[2] > 0 && Math.hypot(hx, hy) < .95f) p.circle(px + hx * r * .85f, py + hy * r * .85f, r * .13f, 0xFF0B1021);
            }
            p.gloss(px, py, r);
        }
    }
}
