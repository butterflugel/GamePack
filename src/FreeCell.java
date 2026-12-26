package com.butterflugel.gamepack;

import java.util.*;

final class FreeCell extends Game {
    ArrayList<ArrayList<Integer>> piles = new ArrayList<>();
    int[] cells = new int[5], home = new int[4];
    int slots;
    transient int fromPile = -1, fromCard = -1, fromCell = -1;

    transient java.util.HashMap<Integer, float[]> shown, from;

    void reset() { clear(); }

    void start() {
        slots = 5 - level;
        Arrays.fill(cells, -1);
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < 52; i++) deck.add(i);
        Collections.shuffle(deck, random);
        for (int i = 0; i < 8; i++) piles.add(new ArrayList<>());
        for (int i = 0; i < 52; i++) piles.get(i % 8).add(deck.get(i));
    }

    static boolean red(int card) { return card / 13 == 1 || card / 13 == 2; }

    private boolean stacks(int card, int onto) { return red(card) != red(onto) && card % 13 == onto % 13 - 1; }

    private boolean toHome(int card) {
        if (card % 13 != home[card / 13]) return false;
        home[card / 13]++;
        return true;
    }

    private void collect() {
        boolean moved = true;
        while (moved) {
            moved = false;
            for (int i = 0; i < 8 + slots; i++) {
                int card = i < 8 ? (piles.get(i).isEmpty() ? -1 : piles.get(i).get(piles.get(i).size() - 1)) : cells[i - 8];
                if (card < 0) continue;
                int rank = card % 13, other = red(card) ? Math.min(home[0], home[3]) : Math.min(home[1], home[2]);
                if ((rank <= 1 || rank <= other) && toHome(card)) {
                    if (i < 8) piles.get(i).remove(piles.get(i).size() - 1);
                    else cells[i - 8] = -1;
                    moved = true;
                    clear();
                }
            }
        }
        if (home[0] + home[1] + home[2] + home[3] == 52) win();
    }

    private void clear() { fromPile = fromCard = fromCell = -1; }

    private float[] size(float w, float h) {
        float cw = Math.min(w / 8, h / 6.5f);
        return new float[]{cw, cw * 1.45f, (w - cw * 8) / 2};
    }

    private float step(int count, float ch, float h) {
        return count < 2 ? ch * .36f : Math.min(ch * .36f, (h - ch * 2.3f) / (count - 1));
    }

    void tap(float x, float y, float w, float h) {
        float[] s = size(w, h);
        int column = (int) Math.floor((x - s[2]) / s[0]);
        if (over || column < 0 || column > 7) return;
        from = shown == null ? null : new java.util.HashMap<>(shown);
        animate(220);
        if (y < s[1]) top(column);
        else if (y > s[1] * 1.2f) pile(column, y, s[1], h);
        if (!over) collect();
    }

    private int picked() {
        if (fromCell >= 0) return cells[fromCell];
        return fromPile >= 0 ? piles.get(fromPile).get(fromCard) : -1;
    }

    private boolean single() { return fromCell >= 0 || fromPile >= 0 && fromCard == piles.get(fromPile).size() - 1; }

    private void take() {
        if (fromCell >= 0) cells[fromCell] = -1;
        else piles.get(fromPile).remove(fromCard);
        clear();
    }

    private void top(int column) {
        if (column >= 4) {
            if (single() && toHome(picked())) take();
            else clear();
        } else if (column < slots) {
            if (single() && cells[column] < 0) {
                cells[column] = picked();
                take();
            } else if (fromCell == column) {
                if (toHome(cells[column])) cells[column] = -1;
                clear();
            } else {
                clear();
                if (cells[column] >= 0) fromCell = column;
            }
        }
    }

    private void pile(int column, float y, float ch, float h) {
        ArrayList<Integer> to = piles.get(column);
        int card = picked();
        if (card >= 0 && (fromCell >= 0 || column != fromPile)) {
            List<Integer> moving = fromCell >= 0 ? Collections.singletonList(card)
                    : new ArrayList<>(piles.get(fromPile).subList(fromCard, piles.get(fromPile).size()));
            int cellsFree = 0, empty = 0;
            for (int i = 0; i < slots; i++) if (cells[i] < 0) cellsFree++;
            for (int i = 0; i < 8; i++) if (i != column && piles.get(i).isEmpty()) empty++;
            boolean fits = to.isEmpty() || stacks(card, to.get(to.size() - 1));
            if (fits && moving.size() <= (cellsFree + 1) << empty) {
                if (fromCell >= 0) cells[fromCell] = -1;
                else piles.get(fromPile).subList(fromCard, piles.get(fromPile).size()).clear();
                to.addAll(moving);
                clear();
                return;
            }
        }
        if (column == fromPile && !to.isEmpty()) {
            if (single()) auto(column);
            clear();
            return;
        }
        clear();
        if (to.isEmpty()) return;
        int index = Math.min(to.size() - 1, Math.max(0, (int) ((y - ch * 1.2f) / step(to.size(), ch, h))));
        for (int i = index; i < to.size() - 1; i++) if (!stacks(to.get(i + 1), to.get(i))) return;
        fromPile = column;
        fromCard = index;
    }

    private void auto(int column) {
        ArrayList<Integer> pile = piles.get(column);
        int card = pile.get(pile.size() - 1);
        if (toHome(card)) {
            pile.remove(pile.size() - 1);
            return;
        }
        for (int i = 0; i < slots; i++) {
            if (cells[i] < 0) {
                cells[i] = card;
                pile.remove(pile.size() - 1);
                return;
            }
        }
    }

    String status() { return won ? "Solved!" : "Build each suit from Ace to King"; }

    String help() { return "Stack cards downward in alternating colors. Free cells (top left) hold one card each. Tap a card, then a destination. Tap the chosen card again to send it home or to a free cell. Not every deal is winnable."; }

    private void card(Pen p, int card, float x, float y, float cw, float ch, boolean chosen) {
        if (shown == null) shown = new java.util.HashMap<>();
        shown.put(card, new float[]{x, y});
        float[] was = from == null ? null : from.get(card);
        if (t < 1 && was != null) {
            x = was[0] + (x - was[0]) * ease();
            y = was[1] + (y - was[1]) * ease();
        }
        Cards.draw(p, card, x, y, cw, ch, chosen);
    }

    void draw(Pen p, float w, float h) {
        float[] s = size(w, h);
        float cw = s[0], ch = s[1];
        for (int i = 0; i < 8; i++) {
            float x = s[2] + i * cw;
            if (i < slots || i >= 4) p.frame(x + 2, 0, cw - 4, ch, cw * .12f, 2, i < 4 ? p.line() : p.accent());
            if (i < slots && cells[i] >= 0) card(p, cells[i], x, 0, cw, ch, fromCell == i);
            if (i >= 4) {
                int suit = i - 4;
                if (home[suit] > 0) card(p, suit * 13 + home[suit] - 1, x, 0, cw, ch, false);
                else p.write(new String[]{"♠", "♥", "♦", "♣"}[suit] + "\uFE0E", x + cw / 2, ch / 2, cw * .5f, p.muted());
            }
            List<Integer> pile = piles.get(i);
            if (pile.isEmpty()) p.frame(x + 2, ch * 1.2f, cw - 4, ch, cw * .12f, 2, p.line());
            for (int k = 0; k < pile.size(); k++) {
                card(p, pile.get(k), x, ch * 1.2f + k * step(pile.size(), ch, h), cw, ch, fromPile == i && k >= fromCard);
            }
        }
    }
}
