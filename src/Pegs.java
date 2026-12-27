package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Pegs extends Game {
    ArrayList<float[]> pegs = new ArrayList<>();
    float bx, by, vx, vy, bucket = 50, dir = 1;
    int balls, age;
    boolean flying;
    private transient float aimX, aimY;
    private transient boolean aiming;

    void reset() { aiming = false; }

    void start() {
        balls = new int[]{10, 9, 8}[level];
        int pattern = random.nextInt(4);
        for (int r = 0; r < 8; r++) {
            float y = 40 + r * 11;
            for (int k = 0; k < 5; k++) {
                float off = k * 9.5f, dy = 0;
                if (pattern == 0) {
                    off += r % 2 * 4.75f;
                    if (off / 9.5f + Math.abs(r - 3.5f) > 5) continue;
                } else if (pattern == 1) {
                    if (r % 2 == 1) continue;
                    dy = (k % 2) * 8;
                } else if (pattern == 2) {
                    if (k > 2) continue;
                    double angle = Math.PI * (r + .5) / 8;
                    off = (float) Math.sin(angle) * (16 + k * 13);
                    y = 78 - (float) Math.cos(angle) * (16 + k * 11);
                } else off = 5 + k * 9 + (float) Math.sin(r * .9) * 3;
                add(50 - off, y + dy);
                if (off > 2) add(50 + off, y + dy);
            }
        }
        int targets = Math.min(pegs.size(), new int[]{8, 12, 16}[level] + Math.min(stage - 1, 8));
        while (targets > 0) {
            float[] peg = pegs.get(random.nextInt(pegs.size()));
            if (peg[2] == 1) continue;
            for (float[] other : pegs) {
                if (other[2] == 0 && Math.abs(other[1] - peg[1]) < .1f && Math.abs(other[0] + peg[0] - 100) < .1f && other != peg) {
                    other[2] = 1;
                    targets--;
                }
            }
            peg[2] = 1;
            targets--;
        }
    }

    private void add(float x, float y) {
        if (x < 4 || x > 96 || y > 126) return;
        for (float[] q : pegs) if (Math.hypot(q[0] - x, q[1] - y) < 6.5f) return;
        pegs.add(new float[]{x, y, 0, 0});
    }

    boolean undoable() { return false; }

    int tickMillis() { return 16; }

    private float[] field(float w, float h) {
        float unit = Math.min(w / 100, h / 140);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 140) / 2};
    }

    void move(float x, float y, float w, float h) {
        float[] f = field(w, h);
        aimX = (x - f[1]) / f[0] - 50;
        aimY = Math.max(3, (y - f[2]) / f[0] - 8);
        aiming = true;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) { fire(); }

    void tap(float x, float y, float w, float h) {
        move(x, y, w, h);
        fire();
    }

    private void fire() {
        if (flying || over || !aiming) return;
        float length = (float) Math.hypot(aimX, aimY);
        bx = 50;
        by = 8;
        vx = aimX / length * 1.7f;
        vy = aimY / length * 1.7f;
        flying = true;
        aiming = false;
        balls--;
        age = 0;
    }

    void tick() {
        if (over) return;
        bucket += dir * .5f;
        if (bucket > 88 || bucket < 12) dir = -dir;
        if (!flying) return;
        age++;
        for (int step = 0; step < 3; step++) {
            vy += .012f;
            bx += vx / 3;
            by += vy / 3;
            if (bx < 2 || bx > 98) {
                vx = bx < 2 ? Math.abs(vx) : -Math.abs(vx);
                bx = Math.max(2, Math.min(98, bx));
            }
            for (float[] peg : pegs) {
                float dx = bx - peg[0], dy = by - peg[1], d = (float) Math.hypot(dx, dy);
                if (d >= 4.4f || d == 0) continue;
                dx /= d;
                dy /= d;
                float along = vx * dx + vy * dy;
                if (along < 0) {
                    vx -= 1.82f * along * dx;
                    vy -= 1.82f * along * dy;
                }
                bx = peg[0] + dx * 4.4f;
                by = peg[1] + dy * 4.4f;
                peg[3] = 1;
            }
        }
        if (age > 500) pegs.removeIf(q -> q[3] == 1);
        if (by < 138) return;
        if (Math.abs(bx - bucket) < 10) balls++;
        flying = false;
        pegs.removeIf(q -> q[3] == 1);
        if (left() == 0) win();
        else if (balls == 0) over = true;
    }

    private int left() {
        int total = 0;
        for (float[] q : pegs) if (q[2] == 1) total++;
        return total;
    }

    String status() { return won ? "All targets cleared!" : over ? "Out of balls" : "Balls " + balls + " · Targets " + left(); }

    String help() { return "Drag to aim and let go to drop a ball. Clear every orange peg. Land in the moving cup to get the ball back."; }

    void draw(Pen p, float w, float h) {
        float[] f = field(w, h);
        float u = f[0], x = f[1], y = f[2];
        p.rect(x, y, u * 100, u * 140, u * 3, p.surface());
        for (float[] q : pegs) {
            p.sphere(x + u * q[0], y + u * q[1], u * 2.4f, q[3] == 1 ? 0xFFFFE066 : q[2] == 1 ? 0xFFF76707 : 0xFF4C6EF5);
        }
        p.rect(x + u * (bucket - 10), y + u * 136, u * 20, u * 4, u * 1.5f, p.accent());
        p.circle(x + u * 50, y + u * 8, u * 3.4f, p.muted());
        if (aiming && !flying) {
            float length = (float) Math.hypot(aimX, aimY), px = 50, py = 8, sx = aimX / length * 1.7f, sy = aimY / length * 1.7f;
            for (int i = 1; i <= 36; i++) {
                sy += .012f;
                px += sx;
                py += sy;
                if (i % 4 == 0 && px > 2 && px < 98 && py < 138) p.circle(x + u * px, y + u * py, u * .8f, p.text());
            }
        }
        if (flying) p.sphere(x + u * bx, y + u * by, u * 2, 0xFFCED4DA);
    }
}
