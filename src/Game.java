package com.butterflugel.gamepack;

import java.io.*;
import java.util.Random;

abstract class Game implements Serializable {
    static final int[] PALETTE = {0xFFE03131, 0xFF1C7ED6, 0xFF2F9E44, 0xFFF08C00, 0xFF9C36B5,
            0xFF0C8599, 0xFFE64980, 0xFF846358, 0xFF5C7CFA, 0xFF82C91E};
    static final String[] IDS = {"sudoku", "mines", "chess", "match", "mahjong", "freecell",
            "water", "breakout", "nonogram", "tetris", "fill", "tap"};
    static final String[] NAMES = {"Sudoku", "Minesweeper", "Chess", "Match Three", "Mahjong", "FreeCell",
            "Water Sort", "Breakout", "Nonogram", "Tetris", "Block Fill", "Tap Match"};

    final Random random = new Random();
    int level;
    boolean over, won;

    static Game create(String id, int level) {
        Game g;
        switch (id) {
            case "sudoku": g = new Sudoku(); break;
            case "mines": g = new Mines(); break;
            case "chess": g = new Chess(); break;
            case "match": g = new Match(); break;
            case "mahjong": g = new Mahjong(); break;
            case "freecell": g = new FreeCell(); break;
            case "water": g = new Water(); break;
            case "breakout": g = new Breakout(); break;
            case "nonogram": g = new Nonogram(); break;
            case "tetris": g = new Tetris(); break;
            case "fill": g = new Fill(); break;
            default: g = new Tap();
        }
        g.level = level;
        g.start();
        return g;
    }

    abstract void start();
    void reset() {}

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        reset();
    }

    abstract String status();
    abstract String help();
    abstract void draw(Pen p, float w, float h);
    void tap(float x, float y, float w, float h) {}
    void swipe(float x1, float y1, float x2, float y2, float w, float h) {}
    void move(float x, float y, float w, float h) {}
    void hold(float x, float y, float w, float h) { tap(x, y, w, h); }
    String[] actions() { return new String[0]; }
    int selectedAction() { return -1; }
    void action(int i) {}
    int tickMillis() { return 0; }
    void tick() {}
    boolean thinking() { return false; }
    void think() {}
    boolean undoable() { return true; }
    int score() { return -1; }

    void win() {
        won = true;
        over = true;
    }

    byte[] pack() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(this);
            }
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static Game unpack(byte[] data) {
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(data))) {
            return (Game) in.readObject();
        } catch (Exception e) {
            return null;
        }
    }
}
