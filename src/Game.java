package com.butterflugel.gamepack;

import java.io.*;
import java.util.Random;

abstract class Game implements Serializable {
    static final int[] PALETTE = {0xFFE03131, 0xFF1C7ED6, 0xFF2F9E44, 0xFFF08C00, 0xFF9C36B5,
            0xFF0C8599, 0xFFE64980, 0xFF846358, 0xFF5C7CFA, 0xFF82C91E,
            0xFF495057, 0xFF15AABF, 0xFFA61E4D, 0xFF5F3DC4};
    static final String[] IDS = {"sudoku", "mines", "chess", "match", "mahjong", "freecell",
            "water", "breakout", "nonogram", "tetris", "fill", "pointers",
            "blocks", "memory", "pool", "hangman", "snake", "numbers", "connect", "twenty", "sokoban", "hanoi", "slide", "words",
            "lights", "kakuro", "hashi", "shikaku", "pong", "flappy", "tower", "reversi", "traffic",
            "echo", "dots", "invaders", "pegs", "merge", "fruit", "bowling", "run", "count"};
    static final String[] NAMES = {"Sudoku", "Minesweeper", "Chess", "Match Three", "Mahjong", "FreeCell",
            "Water Sort", "Breakout", "Nonogram", "Tetris", "Block Fill", "Pointers",
            "Color Blocks", "Memory", "Pool", "Hangman", "Snake", "Match Ten", "Color Connect", "2048", "Sokoban", "Tower of Hanoi", "Sliding Puzzle", "Word Search",
            "Lights On", "Kakuro", "Bridges", "Shikaku", "Pong", "Flappy", "Stack Tower", "Reversi", "Traffic",
            "Color Memory", "Dots and Boxes", "Invaders", "Peg Drop", "Number Merge", "Fruit Merge", "Bowling", "Ball Run", "Quick Count"};

    final Random random = new Random();
    int level, stage = 1, strikes, hints = 3;
    private transient int[] shaking;
    transient int tone = -1;
    boolean over, won;
    transient float t = 1;
    private transient int duration;
    private transient long last;

    static Game create(String id, int level, int stage) {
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
            case "pointers": g = new Pointers(); break;
            case "blocks": g = new Blocks(); break;
            case "memory": g = new Memory(); break;
            case "pool": g = new Pool(); break;
            case "hangman": g = new Hangman(); break;
            case "snake": g = new Snake(); break;
            case "numbers": g = new Numbers(); break;
            case "connect": g = new Connect(); break;
            case "twenty": g = new Twenty(); break;
            case "sokoban": g = new Sokoban(); break;
            case "hanoi": g = new Hanoi(); break;
            case "slide": g = new Slide(); break;
            case "words": g = new WordSearch(); break;
            case "lights": g = new Lights(); break;
            case "kakuro": g = new Kakuro(); break;
            case "hashi": g = new Hashi(); break;
            case "shikaku": g = new Shikaku(); break;
            case "pong": g = new Pong(); break;
            case "flappy": g = new Flappy(); break;
            case "tower": g = new Tower(); break;
            case "reversi": g = new Reversi(); break;
            case "traffic": g = new Traffic(); break;
            case "echo": g = new Echo(); break;
            case "dots": g = new Dots(); break;
            case "invaders": g = new Invaders(); break;
            case "pegs": g = new Pegs(); break;
            case "merge": g = new Merge(); break;
            case "fruit": g = new Fruit(); break;
            case "bowling": g = new Bowling(); break;
            case "run": g = new Run(); break;
            default: g = new Count();
        }
        g.level = level;
        g.stage = stage;
        g.start();
        return g;
    }

    abstract void start();
    void reset() {}

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        t = 1;
        tone = -1;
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

    void animate(int ms) {
        shaking = null;
        duration = ms;
        t = 0;
        last = 0;
    }

    boolean advance(long now) {
        if (t >= 1) return false;
        if (last != 0) t = Math.min(1, t + (now - last) / (float) duration);
        last = now;
        return true;
    }

    float ease() { return 1 - (1 - t) * (1 - t); }

    void release() {}
    void press(float x, float y, float w, float h) {}
    void deselect() { reset(); }
    boolean endless() { return false; }
    boolean waiting() { return realtime(); }
    boolean hintable() { return false; }
    boolean hint() { return false; }

    void useHint() {
        if (hints > 0 && !over && hint()) hints--;
    }
    boolean instant() { return false; }

    boolean strike() {
        if (++strikes >= 3) over = true;
        return over;
    }

    String hearts() { return "♥♥♥".substring(0, Math.max(0, 3 - strikes)) + "♡♡♡".substring(0, Math.min(3, strikes)); }

    void shake(int... items) {
        animate(380);
        shaking = items;
    }

    float wobble(int item, float size) {
        if (t >= 1 || shaking == null) return 0;
        for (int i : shaking) if (i == item) return (float) Math.sin(t * Math.PI * 6) * size * .14f * (1 - t);
        return 0;
    }
    boolean holds() { return false; }
    void carry(Game previous) {}
    boolean realtime() { return false; }
    boolean enabled(int action) { return true; }
    String[] icons() { return null; }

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
