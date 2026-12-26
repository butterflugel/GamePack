package com.butterflugel.gamepack;

final class Pool extends Game {
    final float[] x = new float[16], y = new float[16], vx = new float[16], vy = new float[16];
    final boolean[] sunk = new boolean[16];
    int shots;
    boolean rolling;
    transient float aimX, aimY;
    transient boolean aiming;

    void reset() { aiming = false; }

    void start() {
        x[0] = 50;
        y[0] = 145;
        int ball = 1, count = new int[]{6, 10, 15}[level];
        for (int row = 0; row < 5; row++) {
            for (int k = 0; k <= row && ball <= count; k++, ball++) {
                x[ball] = 50 + (k - row / 2f) * 6.3f;
                y[ball] = 60 - row * 5.6f;
            }
        }
        for (; ball < 16; ball++) sunk[ball] = true;
        shots = new int[]{30, 30, 32}[level];
    }

    boolean undoable() { return false; }

    int tickMillis() { return 16; }

    private float[] table(float w, float h) {
        float unit = Math.min(w / 108, h / 208);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 200) / 2};
    }

    void move(float px, float py, float w, float h) {
        if (rolling || over) return;
        float[] f = table(w, h);
        if (!aiming) {
            aimX = (px - f[1]) / f[0];
            aimY = (py - f[2]) / f[0];
            aiming = true;
        }
        pullX = (px - f[1]) / f[0] - aimX;
        pullY = (py - f[2]) / f[0] - aimY;
    }

    transient float pullX, pullY;

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (!aiming) return;
        aiming = false;
        float length = (float) Math.hypot(pullX, pullY);
        if (length < 3 || rolling || over) return;
        float speed = Math.min(length, 45) * .085f;
        vx[0] = -pullX / length * speed;
        vy[0] = -pullY / length * speed;
        rolling = true;
        shots--;
    }

    void release() { aiming = false; }

    void tick() {
        if (!rolling) return;
        for (int step = 0; step < 4; step++) {
            for (int i = 0; i < 16; i++) {
                if (sunk[i]) continue;
                x[i] += vx[i] / 4;
                y[i] += vy[i] / 4;
                for (int hole = 0; hole < 6; hole++) {
                    if (Math.hypot(x[i] - hole % 2 * 100, y[i] - hole / 2 * 100) < 6.5) {
                        sunk[i] = true;
                        vx[i] = vy[i] = 0;
                    }
                }
                if (sunk[i]) continue;
                if (x[i] < 3 || x[i] > 97) {
                    vx[i] = x[i] < 3 ? Math.abs(vx[i]) : -Math.abs(vx[i]);
                    x[i] = Math.max(3, Math.min(97, x[i]));
                }
                if (y[i] < 3 || y[i] > 197) {
                    vy[i] = y[i] < 3 ? Math.abs(vy[i]) : -Math.abs(vy[i]);
                    y[i] = Math.max(3, Math.min(197, y[i]));
                }
            }
            for (int i = 0; i < 16; i++) {
                for (int j = i + 1; j < 16; j++) {
                    if (sunk[i] || sunk[j]) continue;
                    float dx = x[j] - x[i], dy = y[j] - y[i], d = (float) Math.hypot(dx, dy);
                    if (d >= 6 || d == 0) continue;
                    dx /= d;
                    dy /= d;
                    float push = (vx[i] - vx[j]) * dx + (vy[i] - vy[j]) * dy;
                    if (push > 0) {
                        vx[i] -= push * dx;
                        vy[i] -= push * dy;
                        vx[j] += push * dx;
                        vy[j] += push * dy;
                    }
                    float overlap = (6 - d) / 2;
                    x[i] -= dx * overlap;
                    y[i] -= dy * overlap;
                    x[j] += dx * overlap;
                    y[j] += dy * overlap;
                }
            }
        }
        boolean still = true;
        for (int i = 0; i < 16; i++) {
            vx[i] *= .984f;
            vy[i] *= .984f;
            if (Math.hypot(vx[i], vy[i]) < .04) vx[i] = vy[i] = 0;
            else still = false;
        }
        if (!still) return;
        rolling = false;
        if (sunk[0]) {
            sunk[0] = false;
            x[0] = 50;
            y[0] = 145;
            shots = Math.max(0, shots - 1);
        }
        if (left() == 0) win();
        else if (shots == 0) over = true;
    }

    private int left() {
        int n = 0;
        for (int i = 1; i < 16; i++) if (!sunk[i]) n++;
        return n;
    }

    String status() { return won ? "Table cleared!" : over ? "Out of shots" : "Balls " + left() + " · Shots " + shots; }

    String help() { return "Drag anywhere away from where you want the white ball to go, then let go. Longer drags hit harder. Sink every ball before the shots run out; sinking the white ball costs an extra shot."; }

    void draw(Pen p, float w, float h) {
        float[] f = table(w, h);
        float u = f[0], left = f[1], top = f[2];
        p.rect(left - u * 4, top - u * 4, u * 108, u * 208, u * 6, 0xFF6B4226);
        p.rect(left, top, u * 100, u * 200, u * 2, 0xFF1F6F50);
        for (int hole = 0; hole < 6; hole++) p.circle(left + u * (hole % 2 * 100), top + u * (hole / 2 * 100), u * 5.5f, 0xFF101010);
        for (int i = 15; i >= 0; i--) {
            if (sunk[i]) continue;
            float bx = left + u * x[i], by = top + u * y[i];
            p.circle(bx, by, u * 3, i == 0 ? 0xFFFFFFFF : PALETTE[(i - 1) % PALETTE.length]);
            if (i > 0) {
                p.circle(bx, by, u * 1.6f, 0xFFFFFFFF);
                p.write("" + i, bx, by, u * 2.1f, 0xFF111111);
            }
        }
        float length = (float) Math.hypot(pullX, pullY);
        if (aiming && !rolling && length >= 3) {
            float bx = left + u * x[0], by = top + u * y[0], reach = Math.min(length, 45) * u;
            p.line(bx, by, bx - pullX / length * reach, by - pullY / length * reach, u * .8f, 0xCCFFFFFF);
            p.line(bx + pullX / length * u * 5, by + pullY / length * u * 5,
                    bx + pullX / length * (reach + u * 8), by + pullY / length * (reach + u * 8), u * 1.6f, 0xFFD9A066);
        }
    }
}
