package com.butterflugel.gamepack;

final class Pool extends Game {
    final float[] x = new float[16], y = new float[16], vx = new float[16], vy = new float[16];
    final boolean[] sunk = new boolean[16];
    private final float[][] spot = new float[16][], axis = new float[16][];
    boolean rolling, computer, foul, again;
    private int wait;
    private float planX, planY;
    private String note = "Your shot: solids 1–7";
    private transient float aimX, aimY, pullX, pullY;
    private transient boolean aiming;
    private transient float[] advice;

    void reset() {
        aiming = false;
        advice = null;
    }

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
        for (int i = 0; i < 16; i++) {
            spot[i] = new float[]{0, 0, 1};
            axis[i] = new float[]{0, 1, 0};
        }
    }

    boolean undoable() { return false; }

    int tickMillis() { return 16; }

    private float[] table(float w, float h) {
        float unit = Math.min(w / 112, h / 212);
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
        advice = null;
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
            boolean bad = remaining(computer) > 0 || foul;
            won = computer == bad;
            note = won ? "You win!" : "The computer wins";
        } else if (owns(ball, computer)) again = true;
    }

    private void roll(float[] v, float ax, float ay, float angle) {
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle), dot = v[0] * ax + v[1] * ay;
        float cx = ay * v[2], cy = -ax * v[2], cz = ax * v[1] - ay * v[0];
        v[0] = v[0] * cos + cx * sin + ax * dot * (1 - cos);
        v[1] = v[1] * cos + cy * sin + ay * dot * (1 - cos);
        v[2] = v[2] * cos + cz * sin;
    }

    void tick() {
        if (over) return;
        if (!rolling) {
            if (!computer) return;
            if (wait == 0) plan();
            if (++wait > 90) shoot(planX, planY);
            return;
        }
        for (int step = 0; step < 4 && !over; step++) {
            for (int i = 0; i < 16; i++) {
                if (sunk[i]) continue;
                x[i] += vx[i] / 4;
                y[i] += vy[i] / 4;
                float speed = (float) Math.hypot(vx[i], vy[i]);
                if (speed > 0) {
                    float ax = -vy[i] / speed, ay = vx[i] / speed;
                    roll(spot[i], ax, ay, speed / 4 / 3);
                    roll(axis[i], ax, ay, speed / 4 / 3);
                }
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
        note = computer ? "Computer is aiming" : "Your shot: " + (remaining(false) == 0 ? "sink the 8" : "solids 1–7");
    }

    boolean hintable() { return true; }

    boolean hint() {
        if (computer || rolling) return false;
        advice = best(false);
        return true;
    }

    private void plan() {
        float[] aim = best(true);
        double angle = Math.atan2(aim[1], aim[0]) + random.nextGaussian() * new float[]{.07f, .03f, .008f}[level];
        float speed = Math.min(3.4f, 1.5f + (float) Math.hypot(aim[0], aim[1]) * .02f);
        planX = (float) Math.cos(angle) * speed;
        planY = (float) Math.sin(angle) * speed;
    }

    private float[] best(boolean machine) {
        float bestX = 50 - x[0], bestY = 60 - y[0], best = -1e9f;
        boolean onlyEight = remaining(machine) == 0;
        for (int ball = 1; ball < 16; ball++) {
            if (sunk[ball] || (onlyEight ? ball != 8 : !owns(ball, machine))) continue;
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
        return new float[]{bestX, bestY};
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

    private void stick(Pen p, float bx, float by, float dx, float dy, float pull, float u) {
        float tip = u * (4.5f) + pull;
        p.line(bx - dx * tip, by - dy * tip, bx - dx * (tip + u * 62), by - dy * (tip + u * 62), u * 1.9f, 0xFF7A4A21);
        p.line(bx - dx * tip, by - dy * tip, bx - dx * (tip + u * 40), by - dy * (tip + u * 40), u * 1.3f, 0xFFE0B070);
        p.line(bx - dx * tip, by - dy * tip, bx - dx * (tip + u * 1.5f), by - dy * (tip + u * 1.5f), u * 1.3f, 0xFF4DABF7);
    }

    private void ball(Pen p, int i, float bx, float by, float r) {
        int color = i == 0 ? 0xFFF8F9FA : i == 8 ? 0xFF15161A : PALETTE[(i - 1) % 8];
        p.circle(bx + r * .25f, by + r * .3f, r, 0x55000000);
        p.circle(bx, by, r, i > 8 ? 0xFFF8F9FA : color);
        if (i > 8) {
            float[] a = axis[i];
            float ux = -a[1], uy = a[0], uz = 0, len = (float) Math.hypot(ux, uy);
            if (len < .01f) {
                ux = 1;
                uy = 0;
                len = 1;
            }
            ux /= len;
            uy /= len;
            float vx2 = a[1] * uz - a[2] * uy, vy2 = a[2] * ux - a[0] * uz, vz = a[0] * uy - a[1] * ux;
            for (int k = 0; k < 56; k++) {
                float c = (float) Math.cos(k * Math.PI / 28), s = (float) Math.sin(k * Math.PI / 28);
                if (uz * c + vz * s < -.15f) continue;
                p.circle(bx + (ux * c + vx2 * s) * r * .66f, by + (uy * c + vy2 * s) * r * .66f, r * .34f, color);
            }
        }
        float[] n = spot[i];
        if (i > 0 && n[2] > .2f) {
            float size = r * .5f * (.5f + n[2] / 2);
            p.circle(bx + n[0] * r * .5f, by + n[1] * r * .5f, size, 0xFFFFFFFF);
            p.write("" + i, bx + n[0] * r * .5f, by + n[1] * r * .5f, size * 1.35f, 0xFF111111);
        } else if (i == 0 && n[2] > 0) p.circle(bx + n[0] * r * .7f, by + n[1] * r * .7f, r * .13f, 0xFFE03131);
        p.circle(bx - r * .35f, by - r * .4f, r * .2f, 0x88FFFFFF);
    }

    void draw(Pen p, float w, float h) {
        float[] f = table(w, h);
        float u = f[0], left = f[1], top = f[2];
        p.rect(left - u * 6, top - u * 6, u * 112, u * 212, u * 8, 0xFF5A3620);
        p.rect(left - u * 2.5f, top - u * 2.5f, u * 105, u * 205, u * 3, 0xFF14553C);
        p.rect(left, top, u * 100, u * 200, u, 0xFF1F7A55);
        p.line(left, top + u * 145, left + u * 100, top + u * 145, u * .4f, 0x55FFFFFF);
        for (int hole = 0; hole < 6; hole++) {
            float hx = left + u * (hole % 2 * 100), hy = top + u * (hole / 2 * 100);
            p.circle(hx, hy, u * 6.6f, 0xFFB08D57);
            p.circle(hx, hy, u * 5.6f, 0xFF2B1B10);
            p.circle(hx, hy, u * 4.4f, 0xFF050505);
        }
        for (int i = 15; i >= 0; i--) if (!sunk[i]) ball(p, i, left + u * x[i], top + u * y[i], u * 3);
        if (rolling || over) return;
        float bx = left + u * x[0], by = top + u * y[0];
        if (advice != null && !aiming) p.line(bx, by, bx + advice[0] * u, by + advice[1] * u, u * .9f, 0xFFF08C00);
        if (computer && wait > 0) {
            float speed = (float) Math.hypot(planX, planY), phase = Math.min(1, wait / 90f);
            float pull = phase < .85f ? u * 14 * phase / .85f : u * 14 * (1 - (phase - .85f) / .15f);
            float dx = planX / speed, dy = planY / speed;
            p.line(bx, by, bx + dx * u * 30, by + dy * u * 30, u * .6f, 0x88FFFFFF);
            stick(p, bx, by, dx, dy, pull, u);
        }
        float length = (float) Math.hypot(pullX, pullY);
        if (aiming && !computer && length >= 3) {
            float reach = Math.min(length, 45) * u, dx = -pullX / length, dy = -pullY / length;
            p.line(bx, by, bx + dx * reach * 1.6f, by + dy * reach * 1.6f, u * .6f, 0xCCFFFFFF);
            stick(p, bx, by, dx, dy, reach * .4f, u);
        }
    }
}
