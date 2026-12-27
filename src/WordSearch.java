package com.butterflugel.gamepack;

import java.util.*;

final class WordSearch extends Game {
    private static final int[][] WAYS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}, {-1, 0}, {0, -1}, {-1, -1}, {-1, 1}};
    int n, timeLeft;
    char[] letters;
    String category;
    ArrayList<String> words = new ArrayList<>();
    ArrayList<int[]> places = new ArrayList<>();
    ArrayList<Integer> found = new ArrayList<>();
    transient int anchor = -1, end = -1;
    private transient boolean dragging;

    private transient int advised = -1;

    void reset() {
        anchor = end = advised = -1;
        dragging = false;
    }

    void start() {
        n = new int[]{8, 11, 13}[level];
        timeLeft = new int[]{240000, 270000, 300000}[level];
        String[] group = Words.LIST[random.nextInt(Words.LIST.length)];
        category = group[0];
        List<String> pool = new ArrayList<>(Arrays.asList(group[1].split(" ")));
        Collections.shuffle(pool, random);
        letters = new char[n * n];
        int want = new int[]{6, 9, 12}[level], ways = new int[]{2, 4, 8}[level];
        for (String word : pool) {
            if (words.size() == want) break;
            for (int attempt = 0; attempt < 300 && word.length() <= n; attempt++) {
                int[] way = WAYS[random.nextInt(ways)];
                int x = random.nextInt(n), y = random.nextInt(n);
                int lastX = x + way[0] * (word.length() - 1), lastY = y + way[1] * (word.length() - 1);
                if (lastX < 0 || lastY < 0 || lastX >= n || lastY >= n) continue;
                boolean fits = true;
                for (int k = 0; k < word.length(); k++) {
                    char there = letters[(y + way[1] * k) * n + x + way[0] * k];
                    fits &= there == 0 || there == word.charAt(k);
                }
                if (!fits) continue;
                for (int k = 0; k < word.length(); k++) letters[(y + way[1] * k) * n + x + way[0] * k] = word.charAt(k);
                words.add(word);
                places.add(new int[]{y * n + x, lastY * n + lastX});
                break;
            }
        }
        for (int i = 0; i < n * n; i++) if (letters[i] == 0) letters[i] = (char) ('A' + random.nextInt(26));
    }

    private List<Integer> line(int a, int b) {
        List<Integer> cells = new ArrayList<>();
        int dx = b % n - a % n, dy = b / n - a / n;
        if (dx != 0 && dy != 0 && Math.abs(dx) != Math.abs(dy)) return cells;
        int length = Math.max(Math.abs(dx), Math.abs(dy));
        for (int k = 0; k <= length; k++) cells.add(a + k * (Integer.signum(dy) * n + Integer.signum(dx)));
        return cells;
    }

    void claim(int a, int b) {
        StringBuilder text = new StringBuilder();
        for (int c : line(a, b)) text.append(letters[c]);
        String forward = text.toString(), backward = text.reverse().toString();
        for (int i = 0; i < words.size(); i++) {
            if (found.contains(i) || !words.get(i).equals(forward) && !words.get(i).equals(backward)) continue;
            places.set(i, new int[]{a, b});
            found.add(i);
            break;
        }
        if (found.size() == words.size()) win();
    }

    private Grid grid(float w, float h) { return new Grid(w, h * .74f, n, n); }

    void tap(float x, float y, float w, float h) {
        int at = grid(w, h).at(x, y);
        if (at < 0) anchor = -1;
        if (over || at < 0) return;
        if (anchor < 0 || line(anchor, at).size() < 2) anchor = anchor == at ? -1 : at;
        else {
            claim(anchor, at);
            anchor = -1;
        }
        end = -1;
    }

    void move(float x, float y, float w, float h) {
        int at = grid(w, h).at(x, y);
        if (over || !dragging && at < 0) return;
        if (!dragging) {
            dragging = true;
            anchor = at;
        }
        Grid g = grid(w, h);
        float dx = (x - g.x(anchor % n)) / g.cell - .5f, dy = (y - g.y(anchor / n)) / g.cell - .5f;
        double angle = Math.round(Math.atan2(dy, dx) / (Math.PI / 4)) * (Math.PI / 4);
        int sx = (int) Math.round(Math.cos(angle)), sy = (int) Math.round(Math.sin(angle));
        int length = Math.round((dx * sx + dy * sy) / (sx * sx + sy * sy));
        while (length > 0 && (anchor % n + sx * length < 0 || anchor % n + sx * length >= n
                || anchor / n + sy * length < 0 || anchor / n + sy * length >= n)) length--;
        end = anchor + Math.max(0, length) * (sy * n + sx);
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (anchor >= 0 && end >= 0) claim(anchor, end);
        anchor = end = -1;
    }

    void release() { dragging = false; }

    String status() { int seconds = (timeLeft + 999) / 1000;
        return won ? "All words found!" : over ? "Time is up" : category + " · " + found.size() + " / " + words.size()
                + " · " + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return 250; }

    void tick() {
        if (over) return;
        timeLeft = Math.max(0, timeLeft - 250);
        if (timeLeft == 0) over = true;
    }

    String help() { return "Find every listed word. Drag along it, or tap its first and last letters. Harder levels hide words diagonally and backwards."; }

    private void stripe(Pen p, Grid g, int a, int b, int color) {
        float s = g.cell;
        p.line(g.x(a % n) + s / 2, g.y(a / n) + s / 2, g.x(b % n) + s / 2, g.y(b / n) + s / 2, s * .72f, color);
    }

    boolean hintable() { return true; }

    boolean hint() {
        for (int i = 0; i < words.size(); i++) {
            if (found.contains(i)) continue;
            advised = places.get(i)[0];
            return true;
        }
        return false;
    }

    void draw(Pen p, float w, float h) {
        Grid g = grid(w, h);
        float s = g.cell;
        p.rect(g.x(0), g.y(0), s * n, s * n, s * .2f, p.surface());
        for (int i : found) stripe(p, g, places.get(i)[0], places.get(i)[1], (PALETTE[i % PALETTE.length] & 0x00FFFFFF) | 0x70000000);
        if (anchor >= 0) stripe(p, g, anchor, end >= 0 && !line(anchor, end).isEmpty() ? end : anchor, (p.accent() & 0x00FFFFFF) | 0x80000000);
        if (advised >= 0) p.circle(g.x(advised % n) + s / 2, g.y(advised / n) + s / 2, s * .45f, 0xAAF08C00);
        for (int i = 0; i < n * n; i++) p.write("" + letters[i], g.x(i % n) + s / 2, g.y(i / n) + s / 2, s * .55f, p.text());
        float size = Math.min(w / 24, h * .032f), top = h * .77f;
        for (int i = 0; i < words.size(); i++) {
            float x = w * (i % 2 == 0 ? .27f : .73f), y = top + i / 2 * size * 1.7f;
            boolean done = found.contains(i);
            p.write(words.get(i), x, y, size, done ? p.muted() : p.text());
            if (done) p.line(x - w * .17f, y, x + w * .17f, y, 3, PALETTE[i % PALETTE.length]);
        }
    }
}
