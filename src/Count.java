package com.butterflugel.gamepack;

import java.util.*;

final class Count extends Game {
    ArrayList<float[]> things = new ArrayList<>();
    int round = 1, answer, timeLeft, kind, color;
    int[] choices;

    void start() { next(); }

    private void next() {
        things.clear();
        answer = new int[]{6, 11, 17}[level] + Math.min(round / 2, 14) + random.nextInt(5);
        kind = random.nextInt(5);
        color = random.nextInt(8);
        float speed = new float[]{.25f, .45f, .65f}[level] + Math.min(round, 30) * .008f;
        for (int i = 0; i < answer; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            things.add(new float[]{8 + random.nextInt(84), 8 + random.nextInt(124), (float) Math.cos(a) * speed, (float) Math.sin(a) * speed});
        }
        int size = level == 2 ? 5 : 4, low = answer - random.nextInt(size);
        choices = new int[size];
        for (int i = 0; i < size; i++) choices[i] = low + i;
        timeLeft = new int[]{12000, 10000, 8000}[level];
    }

    boolean endless() { return true; }

    boolean undoable() { return false; }

    boolean realtime() { return true; }

    int tickMillis() { return 16; }

    int score() { return round - 1; }

    void tick() {
        if (over) return;
        for (float[] a : things) {
            a[0] += a[2];
            a[1] += a[3];
            if (a[0] < 5 || a[0] > 95) a[2] = a[0] < 5 ? Math.abs(a[2]) : -Math.abs(a[2]);
            if (a[1] < 5 || a[1] > 135) a[3] = a[1] < 5 ? Math.abs(a[3]) : -Math.abs(a[3]);
        }
        timeLeft -= 16;
        if (timeLeft <= 0 && !strike()) next();
    }

    String[] actions() {
        String[] names = new String[choices.length];
        for (int i = 0; i < names.length; i++) names[i] = "" + choices[i];
        return names;
    }

    void action(int a) {
        if (over) return;
        if (choices[a] == answer) {
            round++;
            next();
        } else if (!strike()) next();
    }

    String status() { return (over ? "It was " + answer : hearts() + " · " + Math.max(0, timeLeft + 999) / 1000 + "s") + " · Solved " + score(); }

    String help() { return "Count the moving shapes and tap the right number before time runs out. Three mistakes end the run."; }

    void draw(Pen p, float w, float h) {
        float u = Math.min(w / 100, h / 140), x = (w - u * 100) / 2, y = (h - u * 140) / 2;
        p.rect(x, y, u * 100, u * 140, u * 4, p.surface());
        for (float[] a : things) Shapes.draw(p, kind, PALETTE[color], x + u * a[0], y + u * a[1], u * 4);
    }
}
