package com.butterflugel.gamepack;

import java.util.*;

final class Chess extends Game {
    int[] board = new int[64];
    int side = 1, castle = 15, passant = -1, quiet, lastFrom = -1, lastTo = -1;
    transient int selected = -1, adviceFrom = -1, adviceTo = -1;
    private transient long deadline;
    String result = "";
    ArrayList<String> seen = new ArrayList<>();
    private static final int[] VALUE = {0, 100, 320, 330, 500, 900, 0};
    private static final int[][] KNIGHT = {{1, 2}, {2, 1}, {2, -1}, {1, -2}, {-1, -2}, {-2, -1}, {-2, 1}, {-1, 2}};
    private static final int[][] KING = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};

    void reset() { selected = adviceFrom = adviceTo = -1; }

    void start() {
        int[] back = {4, 2, 3, 5, 6, 3, 2, 4};
        for (int c = 0; c < 8; c++) {
            board[c] = -back[c];
            board[8 + c] = -1;
            board[48 + c] = 1;
            board[56 + c] = back[c];
        }
    }

    private int piece(int r, int c) { return r < 0 || c < 0 || r > 7 || c > 7 ? 99 : board[r * 8 + c]; }

    boolean attacked(int square, int by) {
        int r = square / 8, c = square % 8;
        if (piece(r + by, c - 1) == by || piece(r + by, c + 1) == by) return true;
        for (int[] d : KNIGHT) if (piece(r + d[0], c + d[1]) == 2 * by) return true;
        for (int[] d : KING) {
            if (piece(r + d[0], c + d[1]) == 6 * by) return true;
            boolean straight = d[0] == 0 || d[1] == 0;
            for (int k = 1; k < 8; k++) {
                int q = piece(r + d[0] * k, c + d[1] * k);
                if (q == 0) continue;
                if (q == 5 * by || q == (straight ? 4 : 3) * by) return true;
                break;
            }
        }
        return false;
    }

    boolean inCheck(int who) {
        for (int i = 0; i < 64; i++) if (board[i] == 6 * who) return attacked(i, -who);
        return false;
    }

    private void pseudo(int from, List<int[]> out) {
        int p = board[from], kind = Math.abs(p), r = from / 8, c = from % 8;
        if (kind == 1) {
            int ahead = r - side;
            if (piece(ahead, c) == 0) {
                out.add(new int[]{from, ahead * 8 + c});
                if (r == (side == 1 ? 6 : 1) && piece(r - 2 * side, c) == 0) out.add(new int[]{from, (r - 2 * side) * 8 + c});
            }
            for (int dc = -1; dc <= 1; dc += 2) {
                int q = piece(ahead, c + dc);
                if (q != 99 && (q * side < 0 || ahead * 8 + c + dc == passant)) out.add(new int[]{from, ahead * 8 + c + dc});
            }
            return;
        }
        int[][] steps = kind == 2 ? KNIGHT : KING;
        for (int[] d : steps) {
            if (kind == 3 && (d[0] == 0 || d[1] == 0)) continue;
            if (kind == 4 && d[0] != 0 && d[1] != 0) continue;
            for (int k = 1; k < 8; k++) {
                int tr = r + d[0] * k, tc = c + d[1] * k, q = piece(tr, tc);
                if (q == 99 || q * side > 0) break;
                out.add(new int[]{from, tr * 8 + tc});
                if (q != 0 || kind == 2 || kind == 6) break;
            }
        }
        int home = side == 1 ? 60 : 4;
        if (kind == 6 && from == home && !attacked(home, -side)) {
            int bit = side == 1 ? 1 : 4;
            if ((castle & bit) != 0 && board[home + 3] == 4 * side && board[home + 1] == 0 && board[home + 2] == 0
                    && !attacked(home + 1, -side)) out.add(new int[]{from, home + 2});
            if ((castle & bit * 2) != 0 && board[home - 4] == 4 * side && board[home - 1] == 0 && board[home - 2] == 0
                    && board[home - 3] == 0 && !attacked(home - 1, -side)) out.add(new int[]{from, home - 2});
        }
    }

    private int[] make(int[] m) {
        int from = m[0], to = m[1], p = board[from];
        int[] undo = {from, to, p, board[to], castle, passant, quiet, -1, 0};
        quiet = Math.abs(p) == 1 || board[to] != 0 ? 0 : quiet + 1;
        if (Math.abs(p) == 1 && to == passant) {
            undo[7] = to + 8 * side;
            undo[8] = board[undo[7]];
            board[undo[7]] = 0;
        }
        board[to] = p;
        board[from] = 0;
        passant = Math.abs(p) == 1 && Math.abs(to - from) == 16 ? (from + to) / 2 : -1;
        if (Math.abs(p) == 1 && (to < 8 || to > 55)) board[to] = 5 * side;
        if (Math.abs(p) == 6 && Math.abs(to - from) == 2) {
            int rook = to > from ? from + 3 : from - 4;
            board[(from + to) / 2] = board[rook];
            board[rook] = 0;
        }
        int[] corners = {63, 56, 7, 0};
        for (int k = 0; k < 4; k++) if (from == corners[k] || to == corners[k]) castle &= ~(1 << k);
        if (from == 60) castle &= ~3;
        if (from == 4) castle &= ~12;
        side = -side;
        return undo;
    }

    private void unmake(int[] u) {
        side = -side;
        int from = u[0], to = u[1];
        board[from] = u[2];
        board[to] = u[3];
        castle = u[4];
        passant = u[5];
        quiet = u[6];
        if (u[7] >= 0) board[u[7]] = u[8];
        if (Math.abs(u[2]) == 6 && Math.abs(to - from) == 2) {
            int rook = to > from ? from + 3 : from - 4;
            board[rook] = board[(from + to) / 2];
            board[(from + to) / 2] = 0;
        }
    }

    List<int[]> legal() {
        List<int[]> all = new ArrayList<>(), out = new ArrayList<>();
        for (int i = 0; i < 64; i++) if (board[i] * side > 0) pseudo(i, all);
        for (int[] m : all) {
            int mover = side;
            int[] u = make(m);
            if (!inCheck(mover)) out.add(m);
            unmake(u);
        }
        return out;
    }

    long perft(int depth) {
        if (depth == 0) return 1;
        long n = 0;
        for (int[] m : legal()) {
            int[] u = make(m);
            n += perft(depth - 1);
            unmake(u);
        }
        return n;
    }

    private int evaluate() {
        int total = 0;
        for (int i = 0; i < 64; i++) {
            int p = board[i], kind = Math.abs(p);
            if (p == 0) continue;
            int centre = 6 - (Math.abs(2 * (i / 8) - 7) + Math.abs(2 * (i % 8) - 7)) / 2;
            int bonus = kind == 1 ? (p > 0 ? 6 - i / 8 : i / 8 - 1) * 8 + centre * 2 : kind == 6 ? -centre * 6 : centre * 5;
            total += Integer.signum(p) * (VALUE[kind] + bonus);
        }
        return total * side;
    }

    private void sort(List<int[]> moves) {
        moves.sort((a, b) -> VALUE[Math.abs(board[b[1]])] - VALUE[Math.abs(board[a[1]])]);
    }

    private int search(int depth, int alpha, int beta, int extra) {
        if (System.currentTimeMillis() > deadline) return evaluate();
        List<int[]> moves = legal();
        if (moves.isEmpty()) return inCheck(side) ? -100000 - depth : 0;
        if (quiet >= 100) return 0;
        if (depth <= 0) {
            int stand = evaluate();
            if (stand >= beta || extra == 0) return stand;
            alpha = Math.max(alpha, stand);
            moves.removeIf(m -> board[m[1]] == 0);
        }
        sort(moves);
        for (int[] m : moves) {
            int[] u = make(m);
            int value = -search(depth - 1, -beta, -alpha, depth <= 0 ? extra - 1 : extra);
            unmake(u);
            if (value >= beta) return value;
            alpha = Math.max(alpha, value);
        }
        return alpha;
    }

    boolean thinking() { return !over && side == -1; }

    private int[] choose(int depth, long budget, boolean careless) {
        List<int[]> moves = legal();
        if (moves.isEmpty()) return null;
        Collections.shuffle(moves, random);
        sort(moves);
        int[] best = moves.get(0);
        deadline = System.currentTimeMillis() + budget;
        for (int d = 0; d <= depth; d++) {
            int[] found = null;
            int top = -1000000;
            for (int[] m : moves) {
                int[] u = make(m);
                int value = -search(d, -1000000, careless ? 1000000 : -top + 1, 3);
                unmake(u);
                if (careless) value += random.nextInt(160);
                if (d > 0 && System.currentTimeMillis() > deadline) return best;
                if (value > top) {
                    top = value;
                    found = m;
                }
            }
            best = found;
            moves.remove(found);
            moves.add(0, found);
        }
        return best;
    }

    void think() {
        int[] best = choose(level, new int[]{300, 700, 1400}[level], level == 0);
        if (best != null) play(best);
    }

    boolean hintable() { return true; }

    boolean hint() {
        if (side != 1) return false;
        int[] best = choose(2, 500, false);
        if (best == null) return false;
        adviceFrom = best[0];
        adviceTo = best[1];
        return true;
    }

    private void play(int[] m) {
        adviceFrom = adviceTo = -1;
        lastFrom = m[0];
        lastTo = m[1];
        animate(260);
        make(m);
        String key = Arrays.toString(board) + side + castle + passant;
        seen.add(key);
        int minor = 0, major = 0;
        for (int p : board) {
            if (Math.abs(p) == 2 || Math.abs(p) == 3) minor++;
            else if (p != 0 && Math.abs(p) != 6) major++;
        }
        if (legal().isEmpty()) {
            over = true;
            won = inCheck(side) && side == -1;
            result = !inCheck(side) ? "Stalemate: draw" : won ? "Checkmate, you win!" : "Checkmate, you lose";
        } else if (quiet >= 100 || Collections.frequency(seen, key) >= 3 || major == 0 && minor <= 1) {
            over = true;
            result = "Draw";
        }
    }

    void tap(float x, float y, float w, float h) {
        int at = new Grid(w, h, 8, 8).at(x, y);
        if (at < 0) selected = -1;
        if (over || side != 1 || at < 0) return;
        if (selected >= 0) {
            for (int[] m : legal()) {
                if (m[0] == selected && m[1] == at) {
                    selected = -1;
                    play(m);
                    return;
                }
            }
        }
        selected = board[at] > 0 ? at : -1;
    }

    String status() {
        if (over) return result;
        return side == -1 ? "Thinking…" : inCheck(1) ? "Check! Your move" : "Your move (White)";
    }

    String help() { return "Tap a piece, then a highlighted square. You play White against the phone. Pawns promote to a queen automatically. Undo takes back your last move and the reply."; }

    void draw(Pen p, float w, float h) {
        Grid g = new Grid(w, h, 8, 8);
        float s = g.cell;
        List<Integer> targets = new ArrayList<>();
        if (selected >= 0 && side == 1) for (int[] m : legal()) if (m[0] == selected) targets.add(m[1]);
        String glyphs = "♟♞♝♜♛♚";
        for (int i = 0; i < 64; i++) {
            float x = g.x(i % 8), y = g.y(i / 8);
            int color = (i / 8 + i % 8) % 2 == 0 ? 0xFFD9DEE8 : 0xFF6F86A6;
            if (i == lastFrom || i == lastTo) color = 0xFFCBB86A;
            if (i == adviceFrom || i == adviceTo) color = 0xFFF08C00;
            if (i == selected) color = 0xFF1098AD;
            p.rect(x, y, s, s, 0, color);
            if (targets.contains(i)) p.circle(x + s / 2, y + s / 2, s * .14f, 0x99108A5A);
        }
        for (int step = 0; step < 65; step++) {
            int i = step < 64 ? step : lastTo;
            if (i < 0 || step < 64 && i == lastTo && t < 1) continue;
            if (step == 64 && t >= 1) continue;
            float x = g.x(i % 8), y = g.y(i / 8);
            if (step == 64) {
                x = g.x(lastFrom % 8) + (x - g.x(lastFrom % 8)) * ease();
                y = g.y(lastFrom / 8) + (y - g.y(lastFrom / 8)) * ease();
            }
            if (board[i] != 0) {
                String glyph = glyphs.substring(Math.abs(board[i]) - 1, Math.abs(board[i])) + "\uFE0E";
                float d = s * .035f;
                int edge = board[i] > 0 ? 0xFF111111 : 0xFFEEEEEE;
                p.write(glyph, x + s / 2 - d, y + s / 2, s * .76f, edge);
                p.write(glyph, x + s / 2 + d, y + s / 2, s * .76f, edge);
                p.write(glyph, x + s / 2, y + s / 2 - d, s * .76f, edge);
                p.write(glyph, x + s / 2, y + s / 2 + d, s * .76f, edge);
                p.write(glyph, x + s / 2, y + s / 2, s * .76f, board[i] > 0 ? 0xFFFFFFFF : 0xFF111111);
            }
        }
    }
}
