package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Fruit extends Game {
    private static final int[] SKIN = {0xFFC92A2A, 0xFFF06595, 0xFF9C36B5, 0xFFF59F00, 0xFFF76707, 0xFFE03131,
            0xFFFAB005, 0xFFFF8787, 0xFFFFD43B, 0xFF8CE99A, 0xFF2F9E44};
    ArrayList<float[]> fruits = new ArrayList<>();
    int next, points, cool, high;
    float aim = 50;
    private transient boolean aiming;

    void reset() { aiming = false; }

    void start() { next = random.nextInt(4); }

    private float radius(float kind) { return 3.2f + kind * (1.9f + kind * .06f); }

    boolean endless() { return true; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return 16; }

    int score() { return points; }

    private float[] field(float w, float h) {
        float unit = Math.min(w / 100, h / 140);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 140) / 2};
    }

    void press(float x, float y, float w, float h) { move(x, y, w, h); }

    void release() { aiming = false; }

    void move(float x, float y, float w, float h) {
        aiming = true;
        float[] f = field(w, h);
        aim = Math.max(radius(next), Math.min(100 - radius(next), (x - f[1]) / f[0]));
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) { drop(); }

    void tap(float x, float y, float w, float h) {
        move(x, y, w, h);
        drop();
    }

    private void drop() {
        if (over || cool > 0) return;
        float x = Math.max(radius(next), Math.min(100 - radius(next), aim));
        fruits.add(new float[]{x, 12, x, 11.7f, next, 0, 0});
        next = random.nextInt(level == 2 ? 5 : 4);
        cool = 30;
    }

    void tick() {
        if (over) return;
        if (cool > 0) cool--;
        for (float[] a : fruits) {
            float vx = (a[0] - a[2]) * .98f, vy = (a[1] - a[3]) * .98f;
            a[2] = a[0];
            a[3] = a[1];
            a[0] += vx;
            a[1] += vy + .09f;
            a[5]++;
        }
        for (int step = 0; step < 6; step++) {
            for (int i = 0; i < fruits.size(); i++) {
                float[] a = fruits.get(i);
                float ra = radius(a[4]);
                if (a[0] < ra) a[0] = ra;
                if (a[0] > 100 - ra) a[0] = 100 - ra;
                if (a[1] > 140 - ra) {
                    a[1] = 140 - ra;
                    a[2] += (a[0] - a[2]) * .1f;
                }
                for (int j = i + 1; j < fruits.size(); j++) {
                    float[] b = fruits.get(j);
                    float dx = b[0] - a[0], dy = b[1] - a[1], d = (float) Math.hypot(dx, dy), reach = ra + radius(b[4]);
                    if (d >= reach) continue;
                    if (a[4] == b[4] && a[4] < SKIN.length - 1) {
                        float kind = a[4] + 1, x = (a[0] + b[0]) / 2, y = (a[1] + b[1]) / 2;
                        fruits.set(i, new float[]{x, y, x, y, kind, 30, a[6]});
                        fruits.remove(j);
                        points += (int) (kind * (kind + 1));
                        break;
                    }
                    if (d < .01f) {
                        dx = .1f;
                        d = .1f;
                    }
                    float push = (reach - d) / d, ma = radius(b[4]) * radius(b[4]), mb = ra * ra, sum = ma + mb;
                    a[0] -= dx * push * ma / sum;
                    a[1] -= dy * push * ma / sum;
                    b[0] += dx * push * mb / sum;
                    b[1] += dy * push * mb / sum;
                }
            }
        }
        for (float[] a : fruits) a[6] += (a[0] - a[2]) / radius(a[4]);
        boolean crowded = false;
        for (float[] a : fruits) crowded |= a[5] > 90 && a[1] - radius(a[4]) < 22;
        high = crowded ? high + 1 : 0;
        if (high > 120) over = true;
    }

    String status() { return (over ? "Box full · " : "") + "Score " + points; }

    String help() { return "Drag to choose where the fruit falls and let go. Two of the same kind merge into a bigger one. Don't let the pile stay above the line."; }

    private void fruit(Pen p, int kind, float x, float y, float r, float angle) {
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
        p.sphere(x, y, r, SKIN[kind]);
        for (int side = -1; side <= 1; side += 2) {
            float ex = side * r * .28f, ey = r * .1f;
            p.circle(x + ex * cos - ey * sin, y + ex * sin + ey * cos, r * .09f, 0xFF212529);
        }
        float mx = r * .14f, my = r * .34f;
        p.line(x - mx * cos - my * sin, y - mx * sin + my * cos, x + mx * cos - my * sin, y + mx * sin + my * cos, r * .08f, 0xFF212529);
        p.line(x + r * .85f * sin, y - r * .85f * cos, x + r * 1.15f * sin, y - r * 1.15f * cos, r * .12f, 0xFF2B8A3E);
    }

    void draw(Pen p, float w, float h) {
        float[] f = field(w, h);
        float u = f[0], x = f[1], y = f[2];
        p.rect(x, y, u * 100, u * 140, u * 4, p.surface());
        p.line(x, y + u * 22, x + u * 100, y + u * 22, u * .5f, high > 0 ? p.danger() : p.line());
        if (aiming && !over) {
            for (float d = 18; d < 137; d += 5) p.line(x + u * aim, y + u * d, x + u * aim, y + u * (d + 2.2f), u * .4f, p.muted());
        }
        for (float[] a : fruits) fruit(p, (int) a[4], x + u * a[0], y + u * a[1], u * radius(a[4]), a[6]);
        if (!over && cool == 0) fruit(p, next, x + u * aim, y + u * 12, u * radius(next), 0);
    }
}
