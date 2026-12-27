package com.butterflugel.gamepack;

import java.util.*;

final class Reversi extends Game {
    int n, side = 1;
    int[] board;
    private transient ArrayList<Integer> turned;
    private transient int advised = -1;

    void reset() { advised = -1; }

    void start() {
        n = level == 0 ? 6 : 8;
        board = new int[n * n];
        int m = n / 2;
        board[(m - 1) * n + m - 1] = board[m * n + m] = -1;
        board[(m - 1) * n + m] = board[m * n + m - 1] = 1;
    }

    private List<Integer> flips(int[] b, int at, int who) {
        List<Integer> all = new ArrayList<>();
        if (b[at] != 0) return all;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                List<Integer> line = new ArrayList<>();
                int r = at / n + dr, c = at % n + dc;
                while (r >= 0 && c >= 0 && r < n && c < n && b[r * n + c] == -who) {
                    line.add(r * n + c);
                    r += dr;
                    c += dc;
                }
                if (r >= 0 && c >= 0 && r < n && c < n && b[r * n + c] == who) all.addAll(line);
            }
        }
        return all;
    }

    private List<Integer> options(int[] b, int who) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < n * n; i++) if (!flips(b, i, who).isEmpty()) out.add(i);
        return out;
    }

    private int[] apply(int[] b, int at, int who) {
        int[] next = b.clone();
        for (int i : flips(b, at, who)) next[i] = who;
        next[at] = who;
        return next;
    }

    private int value(int[] b, int who) {
        int total = 0;
        for (int i = 0; i < n * n; i++) {
            if (b[i] == 0) continue;
            int r = Math.min(i / n, n - 1 - i / n), c = Math.min(i % n, n - 1 - i % n);
            int weight = r == 0 && c == 0 ? 60 : r <= 1 && c <= 1 ? -15 : r == 0 || c == 0 ? 8 : 1;
            total += b[i] * who * weight;
        }
        return total + 4 * (options(b, who).size() - options(b, -who).size());
    }

    private int search(int[] b, int who, int depth, int alpha, int beta) {
        if (depth == 0) return value(b, who);
        List<Integer> moves = options(b, who);
        if (moves.isEmpty()) {
            if (!options(b, -who).isEmpty()) return -search(b, -who, depth - 1, -beta, -alpha);
            int diff = 0;
            for (int v : b) diff += v * who;
            return diff * 1000;
        }
        for (int m : moves) {
            alpha = Math.max(alpha, -search(apply(b, m, who), -who, depth - 1, -beta, -alpha));
            if (alpha >= beta) break;
        }
        return alpha;
    }

    private void play(int at) {
        advised = -1;
        turned = new ArrayList<>(flips(board, at, side));
        board = apply(board, at, side);
        animate(350);
        if (!options(board, -side).isEmpty()) side = -side;
        else if (options(board, side).isEmpty()) {
            over = true;
            won = count(1) > count(-1);
        }
    }

    int count(int who) {
        int c = 0;
        for (int v : board) if (v == who) c++;
        return c;
    }

    boolean thinking() { return !over && side == -1; }

    void think() {
        List<Integer> moves = options(board, -1);
        Collections.shuffle(moves, random);
        int best = moves.get(0), top = -10000000;
        for (int m : moves) {
            int v = -search(apply(board, m, -1), 1, new int[]{0, 2, 4}[level], -10000000, 10000000);
            if (level == 0) v += random.nextInt(60);
            if (v > top) {
                top = v;
                best = m;
            }
        }
        play(best);
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, n, n).at(x, y);
        if (over || side != 1 || at < 0 || flips(board, at, 1).isEmpty()) return;
        play(at);
    }

    String status() {
        String score = " · You (black) " + count(1) + " · CPU " + count(-1);
        return (won ? "You win!" : over ? count(1) == count(-1) ? "Draw" : "You lose" : side == 1 ? "Your move" : "Thinking…") + score;
    }

    String help() { return "You play black. Place a disc so it traps white discs in a line; they turn black. Most discs when nobody can move wins."; }

    boolean hintable() { return true; }

    boolean hint() {
        if (side != 1) return false;
        int top = -10000000;
        for (int m : options(board, 1)) {
            int v = -search(apply(board, m, 1), -1, 2, -10000000, 10000000);
            if (v > top) {
                top = v;
                advised = m;
            }
        }
        return advised >= 0;
    }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, n, n);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * n, s * n, s * .15f, 0xFF1F7A55);
        for (int i = 0; i <= n; i++) {
            p.line(g.x(i), g.y(0), g.x(i), g.y(n), 2, 0xFF14553C);
            p.line(g.x(0), g.y(i), g.x(n), g.y(i), 2, 0xFF14553C);
        }
        for (int i = 0; i < n * n; i++) {
            float x = g.x(i % n) + s / 2, y = g.y(i / n) + s / 2;
            if (i == advised) p.circle(x, y, s * .28f, 0xCCF08C00);
            if (board[i] == 0) {
                if (side == 1 && !over && !flips(board, i, 1).isEmpty()) p.circle(x, y, s * .1f, 0x66000000);
                continue;
            }
            int who = board[i];
            float wide = s * .4f;
            if (t < 1 && turned != null && turned.contains(i)) {
                if (t < .5f) who = -who;
                wide *= Math.max(.1f, Math.abs(1 - 2 * t));
            }
            p.circle(x, y + s * .03f, wide, 0x55000000);
            p.circle(x, y, wide, who == 1 ? 0xFF15161A : 0xFFF8F9FA);
        }
    }
}
