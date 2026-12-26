package com.butterflugel.gamepack;

import java.util.*;

final class Tap extends Game {
    ArrayList<int[]> tiles = new ArrayList<>();
    ArrayList<Integer> tray = new ArrayList<>(), route = new ArrayList<>();

    void start() {
        int count = new int[]{36, 60, 84}[level], kinds = new int[]{6, 8, 10}[level];
        List<int[]> spots = new ArrayList<>();
        for (int z = 0; z < 4; z++) {
            for (int r = 0; r < 6 - z % 2; r++) {
                for (int c = 0; c < 6 - z % 2; c++) spots.add(new int[]{c * 2 + z % 2, r * 2 + z % 2, z, 0, 0});
            }
        }
        Collections.shuffle(spots, random);
        tiles = new ArrayList<>(spots.subList(0, count));
        tiles.sort((a, b) -> a[2] - b[2]);
        boolean[] gone = new boolean[count];
        int kind = 0;
        for (int i = 0; i < count; i++) {
            if (i % 3 == 0) kind = i / 3 % kinds;
            List<Integer> open = new ArrayList<>();
            for (int t = 0; t < count; t++) if (!gone[t] && !covered(t, gone)) open.add(t);
            int pick = open.get(random.nextInt(open.size()));
            gone[pick] = true;
            tiles.get(pick)[3] = kind;
            route.add(pick);
        }
    }

    private boolean covered(int i, boolean[] gone) {
        int[] t = tiles.get(i);
        for (int j = 0; j < tiles.size(); j++) {
            int[] o = tiles.get(j);
            if (!gone[j] && o[2] > t[2] && Math.abs(o[0] - t[0]) < 2 && Math.abs(o[1] - t[1]) < 2) return true;
        }
        return false;
    }

    private boolean[] gone() {
        boolean[] g = new boolean[tiles.size()];
        for (int i = 0; i < g.length; i++) g[i] = tiles.get(i)[4] == 1;
        return g;
    }

    private float[] area(float w, float h) {
        float unit = Math.min(w / 12, h / 14.5f);
        return new float[]{unit, (w - unit * 12) / 2};
    }

    void pick(int i) {
        if (over || tiles.get(i)[4] == 1 || covered(i, gone())) return;
        tiles.get(i)[4] = 1;
        int kind = tiles.get(i)[3], at = tray.lastIndexOf(kind);
        tray.add(at < 0 ? tray.size() : at + 1, kind);
        if (Collections.frequency(tray, kind) == 3) tray.removeIf(k -> k == kind);
        if (tray.size() >= 7) over = true;
        else if (!Arrays.toString(gone()).contains("false") && tray.isEmpty()) win();
    }

    void tap(float x, float y, float w, float h) {
        float[] a = area(w, h);
        for (int i = tiles.size() - 1; i >= 0; i--) {
            int[] t = tiles.get(i);
            float left = a[1] + t[0] * a[0], top = t[1] * a[0];
            if (t[4] == 0 && x >= left && y >= top && x < left + a[0] * 2 && y < top + a[0] * 2) {
                pick(i);
                return;
            }
        }
    }

    String status() { return won ? "All matched!" : over ? "Tray full. Undo or start again" : "Collect three of a kind"; }

    String help() { return "Tap uncovered tiles to move them to the tray. Three of the same shape vanish. The game ends if the tray holds seven."; }

    void draw(Pen p, float w, float h) {
        float[] a = area(w, h);
        float u = a[0];
        boolean[] gone = gone();
        for (int i = 0; i < tiles.size(); i++) {
            int[] t = tiles.get(i);
            if (gone[i]) continue;
            float x = a[1] + t[0] * u, y = t[1] * u;
            boolean hidden = covered(i, gone);
            p.rect(x + 1, y + 1, u * 2 - 2, u * 2 - 2, u * .3f, p.surface());
            p.frame(x + 1, y + 1, u * 2 - 2, u * 2 - 2, u * .3f, 2, p.muted());
            Shapes.draw(p, t[3], x + u, y + u, u * .55f);
            if (hidden) p.rect(x + 1, y + 1, u * 2 - 2, u * 2 - 2, u * .3f, (p.back() & 0x00FFFFFF) | 0xA0000000);
        }
        float slot = Math.min(u * 1.7f, w / 7), left = (w - slot * 7) / 2, top = u * 12.4f;
        for (int k = 0; k < 7; k++) {
            p.frame(left + k * slot + 2, top, slot - 4, slot - 4, slot * .15f, 2, p.accent());
            if (k < tray.size()) Shapes.draw(p, tray.get(k), left + k * slot + slot / 2, top + slot / 2 - 2, slot * .28f);
        }
    }
}
