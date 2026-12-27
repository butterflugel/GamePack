package com.butterflugel.gamepack;

final class Pong extends Game {
    float bx = 50, by = 75, vx, vy, mine = 50, theirs = 50;
    int you, cpu, wait = 60;

    void start() { serve(random.nextBoolean() ? 1 : -1); }

    private void serve(int toward) {
        bx = 50;
        by = 75;
        float speed = new float[]{1f, 1.35f, 1.7f}[level];
        vx = speed * (random.nextFloat() - .5f);
        vy = speed * toward;
        wait = 60;
    }

    private int goal() { return new int[]{5, 7, 9}[level]; }

    private float half() { return new float[]{13, 11, 9}[level]; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return 16; }

    private float[] field(float w, float h) {
        float unit = Math.min(w / 100, h / 150);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 150) / 2};
    }

    void move(float x, float y, float w, float h) {
        float[] f = field(w, h);
        mine = Math.max(half(), Math.min(100 - half(), (x - f[1]) / f[0]));
    }

    void tap(float x, float y, float w, float h) { move(x, y, w, h); }

    void tick() {
        if (over) return;
        float pace = new float[]{.6f, .95f, 1.35f}[level];
        float aim = vy < 0 ? bx : 50;
        theirs += Math.max(-pace, Math.min(pace, aim - theirs));
        theirs = Math.max(half(), Math.min(100 - half(), theirs));
        if (wait > 0) {
            wait--;
            return;
        }
        bx += vx;
        by += vy;
        if (bx < 2) { bx = 2; vx = Math.abs(vx); }
        if (bx > 98) { bx = 98; vx = -Math.abs(vx); }
        if (vy > 0 && by >= 138 && by <= 142) bounce(mine, -1, 138);
        if (vy < 0 && by <= 12 && by >= 8) bounce(theirs, 1, 12);
        if (by > 152) {
            cpu++;
            serve(1);
        } else if (by < -2) {
            you++;
            serve(-1);
        }
        if (you >= goal()) win();
        else if (cpu >= goal()) over = true;
    }

    private void bounce(float paddle, int dir, float line) {
        if (Math.abs(bx - paddle) > half() + 2) return;
        float speed = Math.min(2.6f, (float) Math.hypot(vx, vy) * 1.04f);
        float aim = Math.max(-1, Math.min(1, (bx - paddle) / half())) * 1.0f;
        vx = (float) Math.sin(aim) * speed;
        vy = (float) Math.cos(aim) * speed * dir;
        by = line;
    }

    String status() { return (won ? "You win! " : over ? "You lose. " : "") + "You " + you + " · CPU " + cpu + " · First to " + goal(); }

    String help() { return "Drag to move your paddle at the bottom. Get the ball past the computer. The ball speeds up with every hit."; }

    void draw(Pen p, float w, float h) {
        float[] f = field(w, h);
        float u = f[0], x = f[1], y = f[2];
        p.rect(x, y, u * 100, u * 150, u * 3, p.surface());
        for (int i = 0; i < 10; i++) p.rect(x + u * (i * 10 + 3), y + u * 74.5f, u * 4, u, 0, p.line());
        p.write("" + cpu, x + u * 50, y + u * 55, u * 14, p.muted());
        p.write("" + you, x + u * 50, y + u * 95, u * 14, p.muted());
        p.rect(x + u * (mine - half()), y + u * 140, u * half() * 2, u * 3, u * 1.5f, p.accent());
        p.rect(x + u * (theirs - half()), y + u * 7, u * half() * 2, u * 3, u * 1.5f, p.danger());
        p.circle(x + u * bx, y + u * by, u * 2.2f, p.text());
    }
}
