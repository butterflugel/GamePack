package com.butterflugel.gamepack;

final class Cards {
    static final String[] SUITS = {"♠", "♥", "♦", "♣"};

    static void draw(Pen p, int card, float x, float y, float cw, float ch, boolean chosen) {
        p.rect(x + 1, y, cw - 2, ch, cw * .12f, chosen ? 0xFF99E9F2 : 0xFFFFFFFF);
        p.frame(x + 1, y, cw - 2, ch, cw * .12f, 2, 0xFF495057);
        String rank = new String[]{"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"}[card % 13];
        String suit = SUITS[card / 13] + "\uFE0E";
        int color = FreeCell.red(card) ? 0xFFC92A2A : 0xFF212529;
        p.write(rank + suit, x + cw / 2, y + ch * .18f, cw * .36f, color);
        p.write(suit, x + cw / 2, y + ch * .62f, cw * .6f, color);
    }
}
