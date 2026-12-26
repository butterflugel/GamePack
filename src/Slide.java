package com.butterflugel.gamepack;

final class Slide extends Game {
    int n, moves, gap;
    int[] cells;
    private transient int[] sliding;
    private transient int step;

    void reset() { sliding = null; }

    void start() {
        n = 3 + level;
        cells = new int[n * n];
        do {
            for (int i = 0; i < n * n; i++) cells[i] = (i + 1) % (n * n);
            gap = n * n - 1;
            int previous = -1;
            for (int i = 0; i < n * n * 30; i++) {
                int[] options = {gap - 1, gap + 1, gap - n, gap + n};
                int at = options[random.nextInt(4)];
                if (at < 0 || at >= n * n || at == previous || at / n != gap / n && at % n != gap % n) continue;
                previous = gap;
                cells[gap] = cells[at];
                cells[at] = 0;
                gap = at;
            }
        } while (solved());
    }

    private boolean solved() {
        for (int i = 0; i < n * n - 1; i++) if (cells[i] != i + 1) return false;
        return true;
    }

    void press(int at) {
        if (over || at < 0 || at == gap || at / n != gap / n && at % n != gap % n) return;
        int d = at / n == gap / n ? (at > gap ? 1 : -1) : (at > gap ? n : -n);
        sliding = new int[n * n];
        step = d;
        while (gap != at) {
            cells[gap] = cells[gap + d];
            sliding[gap] = 1;
            cells[gap + d] = 0;
            gap += d;
            moves++;
        }
        animate(140);
        if (solved()) win();
    }

    void tap(float x, float y, float w, float h) { press(new Grid(w, h, n, n).at(x, y)); }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) { press(new Grid(w, h, n, n).at(x1, y1)); }

    String status() { return (won ? "Solved! " : "") + "Moves " + moves; }

    String help() { return "Put the numbers in order, left to right and top to bottom, with the gap last. Tap a tile in the same row or column as the gap to slide it."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * n, s * n, s * .1f, p.surface());
        for (int i = 0; i < n * n; i++) {
            if (cells[i] == 0) continue;
            float x = g.x(i % n), y = g.y(i / n);
            if (t < 1 && sliding != null && sliding[i] == 1) {
                x += (g.x((i + step) % n) - x) * (1 - ease());
                y += (g.y((i + step) / n) - y) * (1 - ease());
            }
            p.rect(x + 3, y + 3, s - 6, s - 6, s * .14f, cells[i] == i + 1 ? p.accent() : p.line());
            p.write("" + cells[i], x + s / 2, y + s / 2, s * .42f, cells[i] == i + 1 ? 0xFFFFFFFF : p.text());
        }
    }
}
