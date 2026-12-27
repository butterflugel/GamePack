package com.butterflugel.gamepack;

import java.util.ArrayList;

final class Invaders extends Game {
    float ship = 50, dir = 1;
    int wave = 1, points, reload, safe;
    ArrayList<float[]> foes = new ArrayList<>(), shots = new ArrayList<>(), bombs = new ArrayList<>();

    void start() { spawn(); }

    private void spawn() {
        foes.clear();
        bombs.clear();
        for (int r = 0; r < Math.min(6, 3 + level + wave / 3); r++) {
            for (int c = 0; c < 7; c++) foes.add(new float[]{12 + c * 11, 12 + r * 9, r});
        }
    }

    boolean endless() { return true; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return 16; }

    int score() { return points; }

    private float[] field(float w, float h) {
        float unit = Math.min(w / 100, h / 140);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 140) / 2};
    }

    void move(float x, float y, float w, float h) {
        float[] f = field(w, h);
        ship = Math.max(6, Math.min(94, (x - f[1]) / f[0]));
    }

    void tap(float x, float y, float w, float h) { move(x, y, w, h); }

    void tick() {
        if (over) return;
        if (safe > 0) safe--;
        if (--reload <= 0) {
            reload = 20;
            shots.add(new float[]{ship, 124});
        }
        float speed = new float[]{.14f, .2f, .28f}[level] + wave * .02f + (30 - Math.min(30, foes.size())) * .006f;
        boolean turn = false;
        for (float[] a : foes) {
            a[0] += speed * dir;
            turn |= a[0] > 94 && dir > 0 || a[0] < 6 && dir < 0;
        }
        if (turn) {
            dir = -dir;
            for (float[] a : foes) a[1] += 4;
        }
        for (int i = shots.size() - 1; i >= 0; i--) {
            float[] s = shots.get(i);
            s[1] -= 2.2f;
            boolean gone = s[1] < 0;
            for (int k = 0; !gone && k < foes.size(); k++) {
                if (Math.abs(foes.get(k)[0] - s[0]) < 4.5f && Math.abs(foes.get(k)[1] - s[1]) < 3.5f) {
                    foes.remove(k);
                    points += 10;
                    gone = true;
                }
            }
            if (gone) shots.remove(i);
        }
        if (!foes.isEmpty() && random.nextInt(1000) < new int[]{14, 24, 38}[level] + wave * 2) {
            float[] a = foes.get(random.nextInt(foes.size()));
            bombs.add(new float[]{a[0], a[1]});
        }
        boolean hit = false;
        for (int i = bombs.size() - 1; i >= 0; i--) {
            float[] b = bombs.get(i);
            b[1] += .8f + level * .2f;
            if (safe == 0 && Math.abs(b[0] - ship) < 5 && b[1] > 125 && b[1] < 133) hit = true;
            if (b[1] > 140) bombs.remove(i);
        }
        for (float[] a : foes) if (a[1] > 122) over = true;
        if (hit) {
            strike();
            safe = 90;
            bombs.clear();
        }
        if (foes.isEmpty()) {
            wave++;
            spawn();
        }
    }

    String status() { return (over ? "Game over" : hearts()) + " · Wave " + wave + " · Score " + points; }

    String help() { return "Drag to move your ship; it fires by itself. Destroy each wave before it reaches you and dodge the falling bolts."; }

    void draw(Pen p, float w, float h) {
        float[] f = field(w, h);
        float u = f[0], x = f[1], y = f[2];
        p.rect(x, y, u * 100, u * 140, u * 3, 0xFF0B1021);
        for (float[] a : foes) {
            float ax = x + u * a[0], ay = y + u * a[1];
            p.rect(ax - u * 3.5f, ay - u * 2.5f, u * 7, u * 4.5f, u * 2, PALETTE[(int) a[2] % 7]);
            p.circle(ax - u * 1.4f, ay - u * .5f, u * .8f, 0xFFFFFFFF);
            p.circle(ax + u * 1.4f, ay - u * .5f, u * .8f, 0xFFFFFFFF);
        }
        for (float[] s : shots) p.rect(x + u * s[0] - u * .4f, y + u * s[1], u * .8f, u * 3, u * .4f, 0xFFFFE066);
        for (float[] b : bombs) p.circle(x + u * b[0], y + u * b[1], u * 1.2f, 0xFFFF6B6B);
        if (safe % 12 < 6) {
            float sx = x + u * ship, sy = y + u * 129;
            p.poly(0xFFFF922B, sx - u * 1.3f, sy + u * 3, sx + u * 1.3f, sy + u * 3, sx, sy + u * (shots.size() % 2 == 0 ? 6.5f : 5.5f));
            p.poly(0xFF1098AD, sx - u * 1.5f, sy - u, sx - u * 6, sy + u * 2, sx - u * 6, sy + u * 3.5f, sx - u * 1.5f, sy + u * 2.5f);
            p.poly(0xFF1098AD, sx + u * 1.5f, sy - u, sx + u * 6, sy + u * 2, sx + u * 6, sy + u * 3.5f, sx + u * 1.5f, sy + u * 2.5f);
            p.poly(0xFFDEE2E6, sx, sy - u * 6, sx + u * 1.4f, sy - u * 3.8f, sx + u * 2.2f, sy + u * 3, sx - u * 2.2f, sy + u * 3, sx - u * 1.4f, sy - u * 3.8f);
            p.circle(sx, sy - u * 1.6f, u, 0xFF22D3EE);
            p.rect(sx - u * 6, sy - u * .5f, u * .8f, u * 2.8f, u * .3f, 0xFFFF6B6B);
            p.rect(sx + u * 5.2f, sy - u * .5f, u * .8f, u * 2.8f, u * .3f, 0xFFFF6B6B);
        }
    }
}
