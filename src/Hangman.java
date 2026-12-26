package com.butterflugel.gamepack;

final class Hangman extends Game {
    private static final String[][] WORDS = {
            {"Animals", "TIGER RABBIT DOLPHIN GIRAFFE PENGUIN MONKEY TURTLE FALCON BADGER OTTER WALRUS PANTHER BUFFALO LIZARD SPARROW CHEETAH KANGAROO HEDGEHOG FLAMINGO OCTOPUS SQUIRREL CROCODILE"},
            {"Food", "BANANA CHEESE BURGER NOODLES PANCAKE AVOCADO BISCUIT MUSTARD PUMPKIN APRICOT COCONUT YOGURT SANDWICH CUCUMBER DUMPLING PINEAPPLE BROCCOLI OMELETTE CINNAMON BLUEBERRY"},
            {"Places", "LIBRARY HARBOR MUSEUM VILLAGE DESERT ISLAND MARKET STADIUM AIRPORT BAKERY CASTLE FOREST VOLCANO GLACIER LIGHTHOUSE HOSPITAL MOUNTAIN WATERFALL"},
            {"Things", "PENCIL WINDOW BUCKET HAMMER CAMERA PILLOW LADDER MIRROR BLANKET COMPASS LANTERN KEYBOARD UMBRELLA BACKPACK TELESCOPE SCISSORS NOTEBOOK CALENDAR"}};
    String word, category;
    int guessed, misses;

    void start() {
        String[] group = WORDS[random.nextInt(WORDS.length)];
        String[] words = group[1].split(" ");
        category = group[0];
        word = words[random.nextInt(words.length)];
    }

    private int allowed() { return new int[]{8, 6, 5}[level]; }

    boolean undoable() { return false; }

    String[] actions() { return "ABCDEFGHIJKLMNOPQRSTUVWXYZ".split(""); }

    boolean enabled(int a) { return (guessed & 1 << a) == 0; }

    void action(int a) {
        if (over || !enabled(a)) return;
        guessed |= 1 << a;
        if (word.indexOf('A' + a) < 0) {
            if (++misses >= allowed()) over = true;
            return;
        }
        for (char c : word.toCharArray()) if ((guessed & 1 << (c - 'A')) == 0) return;
        win();
    }

    String status() { return won ? "You got it!" : over ? "The word was " + word : category + " · Misses left " + (allowed() - misses); }

    String help() { return "Guess the hidden word one letter at a time. The status line shows its category."; }

    void draw(Pen p, float w, float h) {
        float s = Math.min(w, h * .7f) / 10, ox = w / 2 - s * 5, b = s * .25f;
        int c = p.text();
        p.line(ox + s, s * 9, ox + s * 6, s * 9, b, p.muted());
        p.line(ox + s * 2.5f, s * 9, ox + s * 2.5f, s, b, p.muted());
        p.line(ox + s * 2.5f, s, ox + s * 7, s, b, p.muted());
        p.line(ox + s * 7, s, ox + s * 7, s * 2, b, p.muted());
        int parts = (misses * 6 + allowed() - 1) / allowed();
        if (parts > 0) {
            p.circle(ox + s * 7, s * 3, s, c);
            p.circle(ox + s * 7, s * 3, s - b, p.back());
        }
        if (parts > 1) p.line(ox + s * 7, s * 4, ox + s * 7, s * 6.2f, b, c);
        if (parts > 2) p.line(ox + s * 7, s * 4.5f, ox + s * 5.8f, s * 5.5f, b, c);
        if (parts > 3) p.line(ox + s * 7, s * 4.5f, ox + s * 8.2f, s * 5.5f, b, c);
        if (parts > 4) p.line(ox + s * 7, s * 6.2f, ox + s * 6, s * 7.8f, b, c);
        if (parts > 5) p.line(ox + s * 7, s * 6.2f, ox + s * 8, s * 7.8f, b, c);
        float slot = Math.min(w / word.length(), s * 1.4f), left = (w - slot * word.length()) / 2, y = h * .88f;
        for (int i = 0; i < word.length(); i++) {
            char letter = word.charAt(i);
            boolean shown = (guessed & 1 << (letter - 'A')) != 0;
            p.line(left + i * slot + slot * .12f, y, left + (i + 1) * slot - slot * .12f, y, 4, p.muted());
            if (shown || over) p.write("" + letter, left + (i + .5f) * slot, y - slot * .55f, slot * .75f, shown ? p.text() : p.danger());
        }
    }
}
