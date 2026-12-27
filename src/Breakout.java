package com.butterflugel.gamepack;

final class Breakout extends Game {
    final boolean[] bricks = new boolean[48];
    float bx = 50, by = 126, vx, vy, paddle = 50;
    int lives = 3, points, left;
    boolean flying;

    void start() {
        int rows = 4 + level;
        left = rows * 8;
        java.util.Arrays.fill(bricks, 0, left, true);
    }

    private float half() { return new float[]{12, 9, 7}[level]; }

    private float[] field(float w, float h) {
        float unit = Math.min(w / 100, h / 140);
        return new float[]{unit, (w - unit * 100) / 2, (h - unit * 140) / 2};
    }

    void move(float x, float y, float w, float h) {
        float[] f = field(w, h);
        paddle = Math.max(half(), Math.min(100 - half(), (x - f[1]) / f[0]));
        if (!flying) bx = paddle;
    }

    void tap(float x, float y, float w, float h) {
        if (over || flying) return;
        move(x, y, w, h);
        float speed = new float[]{.85f, 1.1f, 1.35f}[level] * (1 + Math.min(stage - 1, 10) * .04f);
        vx = speed * (random.nextBoolean() ? .6f : -.6f);
        vy = -speed * .8f;
        flying = true;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {}

    int tickMillis() { return 16; }

    boolean realtime() { return true; }

    void carry(Game previous) {
        points = ((Breakout) previous).points;
        lives = ((Breakout) previous).lives;
    }

    void tick() {
        if (over || !flying) return;
        bx += vx;
        by += vy;
        if (bx < 2) { bx = 2; vx = Math.abs(vx); }
        if (bx > 98) { bx = 98; vx = -Math.abs(vx); }
        if (by < 2) { by = 2; vy = Math.abs(vy); }
        if (vy > 0 && by >= 128 && by <= 132 && Math.abs(bx - paddle) <= half() + 2) {
            float speed = (float) Math.hypot(vx, vy), aim = Math.max(-1, Math.min(1, (bx - paddle) / half())) * 1.05f;
            vx = (float) Math.sin(aim) * speed;
            vy = -(float) Math.cos(aim) * speed;
            by = 128;
        }
        int col = (int) ((bx - 2) / 12), row = (int) ((by - 14) / 6);
        if (by >= 14 && col >= 0 && col < 8 && row < 6 && bricks[row * 8 + col]) {
            bricks[row * 8 + col] = false;
            left--;
            points += 10;
            float prior = by - vy;
            if (prior >= 14 + row * 6 && prior < 20 + row * 6) vx = -vx;
            else vy = -vy;
            if (left == 0) win();
        }
        if (by > 142) {
            lives--;
            flying = false;
            bx = paddle;
            by = 126;
            if (lives == 0) over = true;
        }
    }

    boolean undoable() { return false; }

    int score() { return points; }

    String status() { return won ? "All bricks broken!" : over ? "Game over · Score " + points : (flying ? "" : "Tap to launch · ") + "Score " + points + " · Lives " + lives; }

    String help() { return "Drag to move the paddle and tap to launch. Break every brick. Where the ball hits the paddle changes its angle."; }

    void draw(Pen p, float w, float h) {
        float[] f = field(w, h);
        float u = f[0], x = f[1], y = f[2];
        p.rect(x, y, u * 100, u * 140, u * 3, p.surface());
        for (int i = 0; i < 48; i++) {
            if (bricks[i]) p.rect(x + u * (2.4f + i % 8 * 12), y + u * (14.4f + i / 8 * 6), u * 11.2f, u * 5.2f, u, PALETTE[i / 8]);
        }
        p.rect(x + u * (paddle - half()), y + u * 130, u * half() * 2, u * 3, u * 1.5f, p.accent());
        p.circle(x + u * bx, y + u * by, u * 2, p.text());
    }
}
