package com.butterflugel.gamepack;

final class Memory extends Game {
    int cols, rows, first = -1, second = -1, wait, turns;
    int[] face;
    boolean[] found;
    transient int flipping = -1;
    private transient int peekA = -1, peekB = -1;

    void start() {
        cols = new int[]{4, 5, 6}[level];
        rows = new int[]{4, 6, 8}[level];
        face = new int[cols * rows];
        found = new boolean[cols * rows];
        for (int i = 0; i < face.length; i++) face[i] = i / 2;
        for (int i = face.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1), c = face[i];
            face[i] = face[j];
            face[j] = c;
        }
    }

    boolean undoable() { return false; }

    int tickMillis() { return 100; }

    void tick() {
        if (wait > 0 && --wait == 0) first = second = -1;
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, cols, rows).at(x, y);
        if (over || at < 0 || found[at] || at == first || at == second) return;
        if (second >= 0) {
            first = second = -1;
            wait = 0;
        }
        peekA = peekB = -1;
        flipping = at;
        animate(200);
        if (first < 0) {
            first = at;
            return;
        }
        turns++;
        if (face[first] == face[at]) {
            found[first] = found[at] = true;
            first = -1;
            for (boolean f : found) if (!f) return;
            win();
        } else {
            second = at;
            wait = 9;
            if (turns >= limit()) over = true;
        }
    }

    private int limit() { return face.length * new int[]{6, 5, 4}[level] / 4; }

    String status() { return won ? "All pairs found!" : over ? "Out of turns" : "Turns left " + (limit() - turns); }

    String help() { return "Turn over two cards at a time and find every matching pair."; }

    void reset() { peekA = peekB = flipping = -1; }

    boolean hintable() { return true; }

    boolean hint() {
        if (first >= 0 && second < 0) peekA = first;
        else {
            first = second = -1;
            wait = 0;
            peekA = -1;
            for (int i = 0; peekA < 0 && i < face.length; i++) if (!found[i]) peekA = i;
        }
        if (peekA < 0) return false;
        for (int i = 0; i < face.length; i++) if (i != peekA && face[i] == face[peekA]) peekB = i;
        return true;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, cols, rows);
        float s = g.cell;
        for (int i = 0; i < face.length; i++) {
            boolean up = found[i] || i == first || i == second;
            float squash = 1;
            if (i == flipping && t < 1) {
                squash = Math.abs(1 - 2 * t);
                if (t < .5f) up = false;
            }
            float wide = (s - 8) * squash, x = g.x(i % cols) + (s - wide) / 2, y = g.y(i / cols) + 4;
            p.rect(x, y, wide, s - 8, s * .14f, up ? p.surface() : p.accent());
            p.frame(x, y, wide, s - 8, s * .14f, i == peekA || i == peekB ? 8 : 2, i == peekA || i == peekB ? 0xFFF08C00 : found[i] ? p.muted() : p.line());
            if (up && squash > .6f) {
                int kind = face[i];
                Shapes.draw(p, kind % 10, PALETTE[kind % 10], x + wide / 2, y + (s - 8) / 2, s * .24f);
                if (kind >= 20) p.frame(x + 8, y + 8, wide - 16, s - 24, s * .1f, 4, p.accent());
                if (kind >= 10 && kind < 20) p.circle(x + wide / 2, y + (s - 8) / 2, s * .07f, p.text());
            }
        }
    }
}
