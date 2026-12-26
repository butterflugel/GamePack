package com.butterflugel.gamepack;

import java.util.*;

final class Solitaire extends Game {
    ArrayList<ArrayList<Integer>> piles = new ArrayList<>();
    ArrayList<Integer> stock = new ArrayList<>(), waste = new ArrayList<>();
    int[] down = new int[7], home = new int[4];
    transient int fromPile = -1, fromCard = -1;
    transient HashMap<Integer, float[]> shown, from;

    void reset() { fromPile = fromCard = -1; }

    void start() {
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < 52; i++) deck.add(i);
        Collections.shuffle(deck, random);
        for (int i = 0; i < 7; i++) {
            ArrayList<Integer> pile = new ArrayList<>(deck.subList(0, i + 1));
            deck.subList(0, i + 1).clear();
            piles.add(pile);
            down[i] = i;
        }
        stock.addAll(deck);
    }

    private float[] size(float w) {
        float cw = w / 7;
        return new float[]{cw, cw * 1.45f};
    }

    private float step(int i, float ch, float h) {
        int count = piles.get(i).size();
        return count < 2 ? ch * .3f : Math.min(ch * .3f, (h - ch * 2.2f) / (count - 1));
    }

    private int top(ArrayList<Integer> list) { return list.get(list.size() - 1); }

    private int held() {
        if (fromPile == 7) return top(waste);
        return fromPile < 0 ? -1 : piles.get(fromPile).get(fromCard);
    }

    private boolean toHome() {
        int card = held();
        boolean single = fromPile == 7 || fromCard == piles.get(fromPile).size() - 1;
        if (!single || card % 13 != home[card / 13]) return false;
        home[card / 13]++;
        take();
        return true;
    }

    private void take() {
        if (fromPile == 7) waste.remove(waste.size() - 1);
        else {
            ArrayList<Integer> pile = piles.get(fromPile);
            pile.subList(fromCard, pile.size()).clear();
            if (down[fromPile] > 0 && down[fromPile] >= pile.size()) down[fromPile] = pile.size() - 1;
        }
        reset();
    }

    private boolean toPile(int i) {
        int card = held();
        ArrayList<Integer> to = piles.get(i);
        boolean fits = to.isEmpty() ? card % 13 == 12
                : FreeCell.red(card) != FreeCell.red(top(to)) && card % 13 == top(to) % 13 - 1;
        if (i == fromPile || !fits) return false;
        List<Integer> moving = fromPile == 7 ? Collections.singletonList(card)
                : new ArrayList<>(piles.get(fromPile).subList(fromCard, piles.get(fromPile).size()));
        to.addAll(moving);
        take();
        return true;
    }

    void tap(float x, float y, float w, float h) {
        float[] s = size(w);
        int column = (int) (x / s[0]);
        if (over || column < 0 || column > 6) return;
        from = shown == null ? null : new HashMap<>(shown);
        animate(220);
        if (y < s[1]) upper(column);
        else if (y > s[1] * 1.15f) lower(column, y, s[1], h);
        if (home[0] + home[1] + home[2] + home[3] == 52) win();
    }

    private void upper(int column) {
        if (column == 0) {
            reset();
            if (stock.isEmpty()) {
                Collections.reverse(waste);
                stock.addAll(waste);
                waste.clear();
            } else {
                for (int i = 0; i < (level == 2 ? 3 : 1) && !stock.isEmpty(); i++) waste.add(stock.remove(stock.size() - 1));
            }
        } else if (column == 1) {
            if (fromPile == 7) {
                toHome();
                reset();
            } else {
                reset();
                if (!waste.isEmpty()) fromPile = 7;
            }
        } else if (column >= 3 && fromPile >= 0) {
            toHome();
            reset();
        }
    }

    private void lower(int column, float y, float ch, float h) {
        ArrayList<Integer> pile = piles.get(column);
        if (fromPile >= 0 && toPile(column)) return;
        if (fromPile == column) {
            toHome();
            reset();
            return;
        }
        reset();
        if (pile.isEmpty()) return;
        int index = Math.min(pile.size() - 1, Math.max(0, (int) ((y - ch * 1.15f) / step(column, ch, h))));
        if (index < down[column]) return;
        fromPile = column;
        fromCard = index;
    }

    String status() { return won ? "Solved!" : "Build each suit from Ace to King"; }

    String help() { return "Stack cards downward in alternating colors; only Kings fill empty columns. Tap the deck to draw (three at a time on Hard). Tap a card, then where it goes. Tap it again to send it home. Not every deal is winnable."; }

    private void card(Pen p, int card, float x, float y, float cw, float ch, boolean chosen) {
        if (shown == null) shown = new HashMap<>();
        shown.put(card, new float[]{x, y});
        float[] was = from == null ? null : from.get(card);
        if (t < 1 && was != null) {
            x = was[0] + (x - was[0]) * ease();
            y = was[1] + (y - was[1]) * ease();
        }
        Cards.draw(p, card, x, y, cw, ch, chosen);
    }

    private void back(Pen p, float x, float y, float cw, float ch) {
        p.rect(x + 1, y, cw - 2, ch, cw * .12f, 0xFF1864AB);
        p.frame(x + cw * .14f, y + ch * .1f, cw * .72f, ch * .8f, cw * .08f, 3, 0xFFA5D8FF);
    }

    void draw(Pen p, float w, float h) {
        float[] s = size(w);
        float cw = s[0], ch = s[1];
        if (stock.isEmpty()) {
            p.frame(2, 0, cw - 4, ch, cw * .12f, 2, p.line());
            p.write("↻", cw / 2, ch / 2, cw * .6f, p.muted());
        } else back(p, 0, 0, cw, ch);
        p.frame(cw + 2, 0, cw - 4, ch, cw * .12f, 2, p.line());
        if (!waste.isEmpty()) {
            if (waste.size() > 1) Cards.draw(p, waste.get(waste.size() - 2), cw, 0, cw, ch, false);
            card(p, top(waste), cw, 0, cw, ch, fromPile == 7);
        }
        for (int i = 0; i < 4; i++) {
            float x = (3 + i) * cw;
            p.frame(x + 2, 0, cw - 4, ch, cw * .12f, 2, p.accent());
            if (home[i] > 0) card(p, i * 13 + home[i] - 1, x, 0, cw, ch, false);
            else p.write(Cards.SUITS[i] + "\uFE0E", x + cw / 2, ch / 2, cw * .5f, p.muted());
        }
        for (int i = 0; i < 7; i++) {
            ArrayList<Integer> pile = piles.get(i);
            if (pile.isEmpty()) p.frame(i * cw + 2, ch * 1.15f, cw - 4, ch, cw * .12f, 2, p.line());
            for (int k = 0; k < pile.size(); k++) {
                float y = ch * 1.15f + k * step(i, ch, h);
                if (k < down[i]) back(p, i * cw, y, cw, ch);
                else card(p, pile.get(k), i * cw, y, cw, ch, fromPile == i && k >= fromCard);
            }
        }
    }
}
