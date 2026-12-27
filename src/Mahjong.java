package com.butterflugel.gamepack;

import java.util.*;

final class Mahjong extends Game {
    ArrayList<int[]> tiles = new ArrayList<>();
    transient int selected = -1, hintA = -1, hintB = -1;

    void reset() { selected = hintA = hintB = -1; }

    void start() {
        do {
            tiles.clear();
            layer(0, 0, 0, wide(), tall());
            layer(1, 2, 2, wide() - 2, tall() - 2);
            if (level > 0) layer(2, 4, 4, wide() - 4, tall() - 4);
            if (level == 2) layer(3, 6, 6, 2, 2);
        } while (!deal(null));
    }

    private int wide() { return new int[]{6, 6, 8}[level]; }

    private int tall() { return new int[]{6, 8, 9}[level]; }

    private void layer(int z, int x, int y, int cols, int rows) {
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) tiles.add(new int[]{x + c * 2, y + r * 2, z, -1, 0});
    }

    private boolean free(int i, boolean[] gone) {
        int[] t = tiles.get(i);
        if (gone[i]) return false;
        boolean left = false, right = false;
        for (int j = 0; j < tiles.size(); j++) {
            int[] o = tiles.get(j);
            if (j == i || gone[j] || Math.abs(o[1] - t[1]) >= 2) continue;
            if (o[2] == t[2] + 1 && Math.abs(o[0] - t[0]) < 2) return false;
            if (o[2] == t[2] && o[0] == t[0] - 2) left = true;
            if (o[2] == t[2] && o[0] == t[0] + 2) right = true;
        }
        return !left || !right;
    }

    private boolean[] gone() {
        boolean[] g = new boolean[tiles.size()];
        for (int i = 0; i < g.length; i++) g[i] = tiles.get(i)[4] == 1;
        return g;
    }

    private boolean deal(List<Integer> faces) {
        List<Integer> pairs = new ArrayList<>();
        if (faces == null) {
            for (int i = 0; i < tiles.size() / 2; i++) pairs.add(i % 34);
        } else {
            Collections.sort(faces);
            for (int i = 0; i < faces.size(); i += 2) pairs.add(faces.get(i));
        }
        Collections.shuffle(pairs, random);
        for (int attempt = 0; attempt < 200; attempt++) {
            boolean[] gone = gone();
            int[] face = new int[tiles.size()];
            route.clear();
            int used = 0;
            while (used < pairs.size()) {
                List<Integer> open = new ArrayList<>();
                for (int i = 0; i < tiles.size(); i++) if (free(i, gone)) open.add(i);
                if (open.size() < 2) break;
                Collections.shuffle(open, random);
                route.add(new int[]{open.get(0), open.get(1)});
                for (int k = 0; k < 2; k++) {
                    face[open.get(k)] = pairs.get(used);
                    gone[open.get(k)] = true;
                }
                used++;
            }
            if (used == pairs.size()) {
                for (int i = 0; i < tiles.size(); i++) if (tiles.get(i)[4] == 0) tiles.get(i)[3] = face[i];
                return true;
            }
        }
        return false;
    }

    int[] pair() {
        boolean[] gone = gone();
        for (int i = 0; i < tiles.size(); i++) {
            if (!free(i, gone)) continue;
            for (int j = i + 1; j < tiles.size(); j++) {
                if (tiles.get(j)[3] == tiles.get(i)[3] && free(j, gone)) return new int[]{i, j};
            }
        }
        return null;
    }

    transient int popA = -1, popB = -1;
    ArrayList<int[]> route = new ArrayList<>();

    void remove(int a, int b) {
        popA = a;
        popB = b;
        animate(300);
        tiles.get(a)[4] = tiles.get(b)[4] = 1;
        selected = hintA = hintB = -1;
        for (int[] t : tiles) if (t[4] == 0) return;
        win();
    }

    String[] actions() { return new String[]{"Shuffle"}; }

    boolean hintable() { return true; }

    boolean hint() {
        int[] found = pair();
        if (found == null) return false;
        hintA = found[0];
        hintB = found[1];
        return true;
    }

    void action(int a) {
        if (over) return;
        List<Integer> faces = new ArrayList<>();
        for (int[] t : tiles) if (t[4] == 0) faces.add(t[3]);
        selected = hintA = hintB = -1;
        deal(faces);
    }

    private float[] box(int i, float w, float h) {
        float unit = Math.min(w / (wide() * 2 + .5f), h / (tall() * 2.6f + 1));
        int[] t = tiles.get(i);
        float ox = (w - unit * wide() * 2) / 2, oy = (h - unit * tall() * 2.6f) / 2, lift = t[2] * unit * .22f;
        return new float[]{ox + t[0] * unit + lift, oy + t[1] * unit * 1.3f - lift, unit * 2, unit * 2.6f};
    }

    void tap(float x, float y, float w, float h) {
        if (over) return;
        boolean[] gone = gone();
        for (int i = tiles.size() - 1; i >= 0; i--) {
            float[] b = box(i, w, h);
            if (gone[i] || x < b[0] || y < b[1] || x > b[0] + b[2] || y > b[1] + b[3]) continue;
            if (!free(i, gone)) return;
            if (selected >= 0 && selected != i && tiles.get(selected)[3] == tiles.get(i)[3]) remove(selected, i);
            else selected = selected == i ? -1 : i;
            return;
        }
        selected = -1;
    }

    String status() {
        int left = 0;
        for (int[] t : tiles) if (t[4] == 0) left++;
        return won ? "All tiles cleared!" : pair() == null ? "No pairs left: Shuffle or Undo" : "Tiles left: " + left;
    }

    String help() { return "Remove matching pairs. A tile is free when nothing lies on it and its left or right side is open. Dimmed tiles are blocked."; }

    void draw(Pen p, float w, float h) {
        boolean[] gone = gone();
        for (int i = 0; i < tiles.size(); i++) {
            boolean popping = t < 1 && (i == popA || i == popB);
            if (gone[i] && !popping) continue;
            float[] b = box(i, w, h);
            if (popping) {
                float k = ease() / 2;
                b = new float[]{b[0] + b[2] * k, b[1] + b[3] * k, b[2] * (1 - ease()), b[3] * (1 - ease())};
            }
            float depth = b[2] * .11f, radius = b[2] * .14f;
            p.rect(b[0] - depth, b[1] + depth, b[2], b[3], radius, 0xFF1E5B45);
            p.rect(b[0] - depth / 2, b[1] + depth / 2, b[2], b[3], radius, 0xFFD9CBA5);
            int fill = i == selected ? 0xFF99E9F2 : i == hintA || i == hintB ? 0xFFFFE066 : gone[i] || free(i, gone) ? 0xFFFFF9EA : 0xFFCFC8B6;
            p.rect(b[0], b[1], b[2], b[3], radius, fill);
            p.frame(b[0], b[1], b[2], b[3], radius, 1.5f, 0xFF8A7F65);
            face(p, tiles.get(i)[3], b[0] + b[2] * .1f, b[1] + b[3] * .08f, b[2] * .8f, b[3] * .84f);
        }
    }

    private void face(Pen p, int face, float x, float y, float w, float h) {
        String[] numbers = {"一", "二", "三", "四", "五", "六", "七", "八", "九"};
        int red = 0xFFC0262C, green = 0xFF22803A, blue = 0xFF1A5FA8;
        float cx = x + w / 2, cy = y + h / 2;
        if (face < 18) {
            int count = face % 9 + 1;
            int cols = count < 4 ? 1 : count == 4 ? 2 : count < 7 ? 2 : 3;
            int rows = (count + cols - 1) / cols;
            for (int k = 0; k < count; k++) {
                int row = k / cols, inRow = Math.min(cols, count - row * cols);
                float px = cx + (k % cols - (inRow - 1) / 2f) * w / Math.max(2, cols);
                float py = y + (row + .5f) * h / rows;
                int color = k % 3 == 0 ? blue : k % 3 == 1 ? red : green;
                if (face < 9) {
                    float r = Math.min(w / Math.max(2, cols), h / Math.max(2, rows)) * .42f;
                    p.circle(px, py, r, color);
                    p.circle(px, py, r * .55f, 0xFFFFF9EA);
                    p.circle(px, py, r * .25f, color);
                } else {
                    float tall = h / Math.max(2, rows) * .72f, wide = w * .14f;
                    p.rect(px - wide / 2, py - tall / 2, wide, tall, wide / 2, count == 1 ? red : green);
                    p.line(px - wide / 2, py, px + wide / 2, py, wide * .25f, 0xFFFFF9EA);
                }
            }
        } else if (face < 27) {
            p.write(numbers[face - 18], cx, y + h * .28f, w * .62f, 0xFF212529);
            p.write("萬", cx, y + h * .73f, w * .62f, red);
        } else if (face < 31) {
            p.write(new String[]{"東", "南", "西", "北"}[face - 27], cx, cy, w * .85f, 0xFF212529);
        } else if (face < 33) {
            p.write(face == 31 ? "中" : "發", cx, cy, w * .85f, face == 31 ? red : green);
        } else {
            p.frame(x + w * .08f, y + h * .12f, w * .84f, h * .76f, w * .12f, w * .09f, blue);
            p.frame(x + w * .24f, y + h * .24f, w * .52f, h * .52f, w * .06f, w * .04f, blue);
        }
    }
}
