package com.butterflugel.gamepack;

final class Pool extends Game {
    final float[] x = new float[16], y = new float[16], vx = new float[16], vy = new float[16];
    final boolean[] sunk = new boolean[16];
    boolean rolling, computer, foul, again;
    int wait;
    String note = "Your shot: solids 1–7";
    private transient float aimX, aimY, pullX, pullY;
    private transient boolean aiming;

    void reset() { aiming = false; }

    void start() {
        x[0] = 50;
        y[0] = 145;
        int[] rack = {1, 9, 2, 10, 8, 3, 11, 4, 12, 5, 13, 6, 14, 7, 15};
        int at = 0;
        for (int row = 0; row < 5; row++) {
            for (int k = 0; k <= row; k++, at++) {
                x[rack[at]] = 50 + (k - row / 2f) * 6.2f;
                y[rack[at]] = 62 - row * 5.5f;
            }
        }
    }

    boolean undoable() { return false; }

    int tickMillis() { return 16; }

    private float[] table(float w, float h) {
        float unit = Math.min(w / 108, h / 208);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 200) / 2};
    }

    void move(float px, float py, float w, float h) {
        if (rolling || over || computer) return;
        float[] f = table(w, h);
        float tx = (px - f[1]) / f[0], ty = (py - f[2]) / f[0];
        if (!aiming) {
            aimX = tx;
            aimY = ty;
            aiming = true;
        }
        pullX = tx - aimX;
        pullY = ty - aimY;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (!aiming) return;
        aiming = false;
        float length = (float) Math.hypot(pullX, pullY);
        if (length < 3 || rolling || over || computer) return;
        float speed = Math.min(length, 45) * .085f;
        shoot(-pullX / length * speed, -pullY / length * speed);
    }

    void release() { aiming = false; }

    private void shoot(float sx, float sy) {
        vx[0] = sx;
        vy[0] = sy;
        rolling = true;
        foul = again = false;
    }

    private boolean owns(int ball, boolean machine) { return machine ? ball > 8 : ball > 0 && ball < 8; }

    private int remaining(boolean machine) {
        int n = 0;
        for (int i = 1; i < 16; i++) if (owns(i, machine) && !sunk[i]) n++;
        return n;
    }

    private void pot(int ball) {
        sunk[ball] = true;
        vx[ball] = vy[ball] = 0;
        if (ball == 0) foul = true;
        else if (ball == 8) {
            over = true;
            won = computer == (remaining(computer) > 0 || foul);
            note = won ? "You win!" : "The computer wins";
        } else if (owns(ball, computer)) again = true;
    }

    void tick() {
        if (over) return;
        if (!rolling) {
            if (computer && ++wait > 50) plan();
            return;
        }
        for (int step = 0; step < 4 && !over; step++) {
            for (int i = 0; i < 16; i++) {
                if (sunk[i]) continue;
                x[i] += vx[i] / 4;
                y[i] += vy[i] / 4;
                for (int hole = 0; hole < 6 && !sunk[i]; hole++) {
                    if (Math.hypot(x[i] - hole % 2 * 100, y[i] - hole / 2 * 100) < 6.5) pot(i);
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
        if (over) {
            rolling = false;
            return;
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
        wait = 0;
        if (foul) {
            sunk[0] = false;
            x[0] = 50;
            y[0] = 145;
            for (int i = 1; i < 16; i++) {
                if (!sunk[i] && Math.hypot(x[i] - x[0], y[i] - y[0]) < 6) {
                    x[0] = 8 + random.nextInt(85);
                    i = 0;
                }
            }
        }
        if (foul || !again) computer = !computer;
        note = computer ? "Computer's turn: stripes" : "Your shot: " + (remaining(false) == 0 ? "sink the 8" : "solids 1–7");
    }

    private void plan() {
        float bestX = 50 - x[0], bestY = 60 - y[0], best = -1e9f;
        boolean onlyEight = remaining(true) == 0;
        for (int ball = 1; ball < 16; ball++) {
            if (sunk[ball] || (onlyEight ? ball != 8 : !owns(ball, true))) continue;
            if (best == -1e9f) {
                bestX = x[ball] - x[0];
                bestY = y[ball] - y[0];
            }
            for (int hole = 0; hole < 6; hole++) {
                float hx = hole % 2 * 100, hy = hole / 2 * 100;
                float toHole = (float) Math.hypot(hx - x[ball], hy - y[ball]);
                float gx = x[ball] - (hx - x[ball]) / toHole * 6, gy = y[ball] - (hy - y[ball]) / toHole * 6;
                float toGhost = (float) Math.hypot(gx - x[0], gy - y[0]);
                if (toGhost < 1) continue;
                float cut = ((gx - x[0]) * (hx - x[ball]) + (gy - y[0]) * (hy - y[ball])) / toGhost / toHole;
                if (cut < .25f) continue;
                float value = cut * 100 - toHole * .3f - toGhost * .2f;
                if (blocked(x[0], y[0], gx, gy, ball)) value -= 200;
                if (blocked(x[ball], y[ball], hx, hy, ball)) value -= 120;
                if (value > best) {
                    best = value;
                    bestX = gx - x[0];
                    bestY = gy - y[0];
                }
            }
        }
        float length = Math.max(.1f, (float) Math.hypot(bestX, bestY));
        double angle = Math.atan2(bestY, bestX) + random.nextGaussian() * new float[]{.06f, .03f, .012f}[level];
        float speed = Math.min(3.4f, 1.4f + length * .02f);
        shoot((float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed);
    }

    private boolean blocked(float ax, float ay, float bx, float by, int target) {
        float dx = bx - ax, dy = by - ay, squared = Math.max(.01f, dx * dx + dy * dy);
        for (int i = 1; i < 16; i++) {
            if (sunk[i] || i == target) continue;
            float u = Math.max(0, Math.min(1, ((x[i] - ax) * dx + (y[i] - ay) * dy) / squared));
            if (Math.hypot(ax + dx * u - x[i], ay + dy * u - y[i]) < 6) return true;
        }
        return false;
    }

    String status() { return note + (over ? "" : " · You " + remaining(false) + " · CPU " + remaining(true)); }

    String help() { return "Eight-ball against the computer. You play solids, it plays stripes. Drag away from where the white ball should go, then let go. Potting your ball earns another shot. Sink the 8 only after your group is gone."; }

    void draw(Pen p, float w, float h) {
        float[] f = table(w, h);
        float u = f[0], left = f[1], top = f[2];
        p.rect(left - u * 4, top - u * 4, u * 108, u * 208, u * 6, 0xFF6B4226);
        p.rect(left, top, u * 100, u * 200, u * 2, 0xFF1F6F50);
        for (int hole = 0; hole < 6; hole++) p.circle(left + u * (hole % 2 * 100), top + u * (hole / 2 * 100), u * 5.5f, 0xFF101010);
        for (int i = 15; i >= 0; i--) {
            if (sunk[i]) continue;
            float bx = left + u * x[i], by = top + u * y[i];
            int color = i == 0 ? 0xFFFFFFFF : i == 8 ? 0xFF111111 : PALETTE[(i - 1) % 8];
            p.circle(bx, by, u * 3, i > 8 ? 0xFFFFFFFF : color);
            if (i > 8) p.rect(bx - u * 2.6f, by - u * 1.4f, u * 5.2f, u * 2.8f, u, color);
            if (i > 0) {
                p.circle(bx, by, u * 1.5f, 0xFFFFFFFF);
                p.write("" + i, bx, by, u * 2, 0xFF111111);
            }
        }
        float length = (float) Math.hypot(pullX, pullY);
        if (aiming && !rolling && length >= 3) {
            float bx = left + u * x[0], by = top + u * y[0], reach = Math.min(length, 45) * u;
            float dx = pullX / length, dy = pullY / length;
            p.line(bx, by, bx - dx * reach, by - dy * reach, u * .8f, 0xCCFFFFFF);
            p.line(bx + dx * u * 5, by + dy * u * 5, bx + dx * (reach + u * 8), by + dy * (reach + u * 8), u * 1.6f, 0xFFD9A066);
        }
    }
}
