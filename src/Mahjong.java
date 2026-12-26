package com.butterflugel.gamepack;

import java.util.*;

final class Mahjong extends Game {
    ArrayList<int[]> tiles = new ArrayList<>();
    transient int selected = -1, hintA = -1, hintB = -1;

    void reset() { selected = hintA = hintB = -1; }

    void start() {
        do {
            tiles.clear();
            layer(0, 0, 0, 8, level == 0 ? 6 : 8);
            layer(1, 2, 2, 6, level == 0 ? 4 : 6);
            if (level == 1) layer(2, 4, 4, 4, 2);
            if (level == 2) {
                layer(2, 4, 4, 4, 4);
                layer(3, 6, 6, 2, 2);
            }
        } while (!deal(null));
    }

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
            int used = 0;
            while (used < pairs.size()) {
                List<Integer> open = new ArrayList<>();
                for (int i = 0; i < tiles.size(); i++) if (free(i, gone)) open.add(i);
                if (open.size() < 2) break;
                Collections.shuffle(open, random);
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

    void remove(int a, int b) {
        tiles.get(a)[4] = tiles.get(b)[4] = 1;
        selected = hintA = hintB = -1;
        for (int[] t : tiles) if (t[4] == 0) return;
        win();
    }

    String[] actions() { return new String[]{"Hint", "Shuffle"}; }

    void action(int a) {
        if (over) return;
        if (a == 0) {
            int[] found = pair();
            if (found != null) {
                hintA = found[0];
                hintB = found[1];
            }
            return;
        }
        List<Integer> faces = new ArrayList<>();
        for (int[] t : tiles) if (t[4] == 0) faces.add(t[3]);
        selected = hintA = hintB = -1;
        deal(faces);
    }

    private float[] box(int i, float w, float h) {
        float unit = Math.min(w / 16.8f, h / ((level == 0 ? 12 : 16) * 1.3f + 1));
        int[] t = tiles.get(i);
        float ox = (w - unit * 16) / 2, oy = (h - unit * (level == 0 ? 12 : 16) * 1.3f) / 2, lift = t[2] * unit * .22f;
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
    }

    String status() {
        int left = 0;
        for (int[] t : tiles) if (t[4] == 0) left++;
        return won ? "All tiles cleared!" : pair() == null ? "No pairs left: Shuffle or Undo" : "Tiles left: " + left;
    }

    String help() { return "Remove matching pairs. A tile is free when nothing lies on it and its left or right side is open. Dimmed tiles are blocked."; }

    void draw(Pen p, float w, float h) {
        boolean[] gone = gone();
        String[] honors = {"E", "S", "W", "N", "中", "發", "□"};
        String[] suits = {"●", "∥", "萬"};
        int[] colors = {0xFF1C7ED6, 0xFF2F9E44, 0xFFC92A2A};
        for (int i = 0; i < tiles.size(); i++) {
            if (gone[i]) continue;
            float[] b = box(i, w, h);
            int face = tiles.get(i)[3];
            int fill = i == selected ? 0xFF99E9F2 : i == hintA || i == hintB ? 0xFFFFE066 : free(i, gone) ? 0xFFFFF9EC : 0xFFC9C4B8;
            p.rect(b[0], b[1], b[2], b[3], b[2] * .14f, fill);
            p.frame(b[0], b[1], b[2], b[3], b[2] * .14f, 2, 0xFF5C5648);
            float cx = b[0] + b[2] / 2;
            if (face < 27) {
                p.write("" + (face % 9 + 1), cx, b[1] + b[3] * .32f, b[2] * .55f, 0xFF212529);
                p.write(suits[face / 9], cx, b[1] + b[3] * .72f, b[2] * .5f, colors[face / 9]);
            } else {
                p.write(honors[face - 27], cx, b[1] + b[3] / 2, b[2] * .65f, face == 31 ? 0xFFC92A2A : face == 32 ? 0xFF2F9E44 : 0xFF1864AB);
            }
        }
    }
}
