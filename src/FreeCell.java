package com.butterflugel.gamepack;

import java.util.*;

final class FreeCell extends Game {
    ArrayList<ArrayList<Integer>> piles = new ArrayList<>();
    int[] cells = new int[5], home = new int[4];
    int slots;
    transient int fromPile = -1, fromCard = -1, fromCell = -1;
    private transient HashMap<Integer, float[]> shown, from;
    private transient boolean pressed, dragging;
    private transient float startX, startY, dragX, dragY;

    private transient int tip = -1;

    void reset() {
        tip = -1;
        clear();
        pressed = dragging = false;
    }

    void start() {
        slots = 5 - level;
        Arrays.fill(cells, -1);
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < 52; i++) deck.add(i);
        for (int i = 0; i < 8; i++) piles.add(new ArrayList<>());
        do {
            Collections.shuffle(deck, random);
            for (List<Integer> pile : piles) pile.clear();
            for (int i = 0; i < 52; i++) piles.get(i % 8).add(deck.get(i));
        } while (!FreeSolver.wins(piles, slots, 40000));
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
        return new float[]{cw, cw * 1.55f, (w - cw * 8) / 2};
    }

    private float step(int count, float ch, float h) {
        return count < 2 ? ch * .36f : Math.min(ch * .36f, (h - ch * 2.3f) / (count - 1));
    }

    private int column(float x, float w, float h) {
        float[] s = size(w, h);
        int column = (int) Math.floor((x - s[2]) / s[0]);
        return column < 0 || column > 7 ? -1 : column;
    }

    private int cardAt(int column, float y, float ch, float h) {
        ArrayList<Integer> pile = piles.get(column);
        if (pile.isEmpty()) return -1;
        float gap = step(pile.size(), ch, h), first = ch * 1.2f;
        if (y < first || y > first + (pile.size() - 1) * gap + ch) return -1;
        int index = Math.min(pile.size() - 1, (int) ((y - first) / gap));
        for (int i = index; i < pile.size() - 1; i++) if (!stacks(pile.get(i + 1), pile.get(i))) return -1;
        return index;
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

    private boolean toTop(int column) {
        if (picked() < 0 || !single()) return false;
        if (column >= 4) {
            if (!toHome(picked())) return false;
        } else {
            if (column >= slots || cells[column] >= 0) return false;
            cells[column] = picked();
        }
        take();
        return true;
    }

    private boolean toPile(int column) {
        int card = picked();
        if (card < 0 || fromCell < 0 && column == fromPile) return false;
        ArrayList<Integer> to = piles.get(column);
        List<Integer> moving = fromCell >= 0 ? Collections.singletonList(card)
                : new ArrayList<>(piles.get(fromPile).subList(fromCard, piles.get(fromPile).size()));
        if (!to.isEmpty() && !stacks(card, to.get(to.size() - 1))) return false;
        if (fromCell >= 0) cells[fromCell] = -1;
        else piles.get(fromPile).subList(fromCard, piles.get(fromPile).size()).clear();
        to.addAll(moving);
        clear();
        return true;
    }

    private void settle() {
        tip = -1;
        from = shown == null ? null : new HashMap<>(shown);
        animate(220);
    }

    void tap(float x, float y, float w, float h) {
        float[] s = size(w, h);
        int column = column(x, w, h);
        if (column < 0) clear();
        if (over || column < 0) return;
        settle();
        if (y < s[1]) {
            if (toTop(column)) {
                collect();
                return;
            }
            boolean again = column < slots && fromCell == column;
            clear();
            if (again && toHome(cells[column])) cells[column] = -1;
            else if (!again && column < slots && cells[column] >= 0) fromCell = column;
        } else if (y >= s[1] * 1.2f) {
            if (toPile(column)) {
                collect();
                return;
            }
            int index = cardAt(column, y, s[1], h);
            boolean again = column == fromPile && index >= 0;
            if (again && single()) auto(column);
            clear();
            if (!again && index >= 0) {
                fromPile = column;
                fromCard = index;
            }
        } else clear();
        collect();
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

    void move(float x, float y, float w, float h) {
        if (over) return;
        if (!pressed) {
            pressed = true;
            float[] s = size(w, h);
            int column = column(x, w, h);
            if (column < 0) return;
            clear();
            if (y < s[1]) {
                if (column < slots && cells[column] >= 0) fromCell = column;
            } else {
                int index = cardAt(column, y, s[1], h);
                if (index >= 0) {
                    fromPile = column;
                    fromCard = index;
                }
            }
            dragging = picked() >= 0;
            startX = x;
            startY = y;
        }
        dragX = x - startX;
        dragY = y - startY;
    }

    void swipe(float x1, float y1, float x2, float y2, float w, float h) {
        if (!dragging) return;
        float[] s = size(w, h);
        dragging = false;
        if (Math.hypot(x2 - x1, y2 - y1) < s[0] * .35f) {
            clear();
            tap(x1, y1, w, h);
            return;
        }
        settle();
        int column = column(x2, w, h);
        if (column >= 0 && (y2 < s[1] * 1.2f ? toTop(column) : toPile(column))) collect();
        clear();
    }

    void release() { pressed = dragging = false; }

    String status() { return won ? "Solved!" : "Build each suit from Ace to King"; }

    String help() { return "Stack cards downward in alternating colors; any ordered run moves together. Free cells (top left) hold one card each. Drag cards, or tap a card and then a destination. Tap the chosen card again to send it home or to a free cell. Every deal can be won."; }

    private void card(Pen p, List<float[]> front, int card, float x, float y, boolean chosen, boolean held) {
        float[] was = from == null ? null : from.get(card);
        boolean travelling = false;
        if (held && dragging) {
            x += dragX;
            y += dragY;
            travelling = true;
        } else if (t < 1 && was != null && (Math.abs(was[0] - x) > 1 || Math.abs(was[1] - y) > 1)) {
            x = was[0] + (x - was[0]) * ease();
            y = was[1] + (y - was[1]) * ease();
            travelling = true;
        }
        shown.put(card, new float[]{x, y});
        float[] item = {card, x, y, chosen ? 1 : 0};
        if (travelling) front.add(item);
        else Cards.draw(p, card, x, y, cardWidth, cardWidth * 1.55f, chosen);
    }

    private transient float cardWidth;

    boolean hintable() { return true; }

    boolean hint() {
        for (int i = 0; i < 8; i++) {
            if (piles.get(i).isEmpty()) continue;
            int card = piles.get(i).get(piles.get(i).size() - 1);
            if (card % 13 == home[card / 13]) return show(card);
        }
        for (int i = 0; i < 8 + slots; i++) {
            int index = 0, card;
            if (i < 8) {
                List<Integer> pile = piles.get(i);
                if (pile.isEmpty()) continue;
                index = pile.size() - 1;
                while (index > 0 && stacks(pile.get(index), pile.get(index - 1))) index--;
                card = pile.get(index);
                if (index > 0 && stacks(card, pile.get(index - 1))) continue;
            } else card = cells[i - 8];
            if (card < 0) continue;
            for (int to = 0; to < 8; to++) {
                List<Integer> pile = piles.get(to);
                if (to != i && !pile.isEmpty() && stacks(card, pile.get(pile.size() - 1))) return show(card);
            }
            if (i < 8 && index > 0) for (int to = 0; to < 8; to++) if (piles.get(to).isEmpty()) return show(card);
        }
        for (int i = 0; i < slots; i++) {
            if (cells[i] >= 0) continue;
            for (List<Integer> pile : piles) if (!pile.isEmpty()) return show(pile.get(pile.size() - 1));
        }
        return false;
    }

    private boolean show(int card) {
        tip = card;
        return true;
    }

    void draw(Pen p, float w, float h) {
        float[] s = size(w, h);
        float cw = s[0], ch = s[1];
        cardWidth = cw;
        if (shown == null) shown = new HashMap<>();
        List<float[]> front = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            float x = s[2] + i * cw;
            if (i < slots || i >= 4) p.frame(x + 2, 0, cw - 4, ch, cw * .12f, 2, i < 4 ? p.line() : p.accent());
            if (i >= 4) {
                int suit = i - 4;
                p.write(Cards.SUITS[suit] + "\uFE0E", x + cw / 2, ch / 2, cw * .5f, p.muted());
            }
            if (piles.get(i).isEmpty()) p.frame(x + 2, ch * 1.2f, cw - 4, ch, cw * .12f, 2, p.line());
        }
        for (int i = 0; i < 8; i++) {
            float x = s[2] + i * cw;
            if (i < slots && cells[i] >= 0) card(p, front, cells[i], x, 0, fromCell == i, fromCell == i);
            if (i >= 4) {
                int suit = i - 4;
                if (home[suit] > 1) Cards.draw(p, suit * 13 + home[suit] - 2, x, 0, cw, ch, false);
                if (home[suit] > 0) card(p, front, suit * 13 + home[suit] - 1, x, 0, false, false);
            }
            List<Integer> pile = piles.get(i);
            for (int k = 0; k < pile.size(); k++) {
                boolean held = fromPile == i && k >= fromCard;
                card(p, front, pile.get(k), x, ch * 1.2f + k * step(pile.size(), ch, h), held, held);
            }
        }
        float[] mark = tip < 0 ? null : shown.get(tip);
        if (mark != null) p.frame(mark[0], mark[1], cw, ch, cw * .12f, 7, 0xFFF08C00);
        for (float[] c : front) Cards.draw(p, (int) c[0], c[1], c[2], cw, ch, c[3] == 1);
    }
}
