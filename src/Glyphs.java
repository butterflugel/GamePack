package com.butterflugel.gamepack;

final class Glyphs {
    static void draw(Pen p, String id, float size) {
        float s = size / 10;
        int[] c = Game.PALETTE;
        p.rect(0, 0, size, size, s * 2.2f, (p.accent() & 0x00FFFFFF) | 0x26000000);
        switch (id) {
            case "sudoku": p.write("9", s * 5, s * 5, s * 7, p.text()); break;
            case "mines":
                p.circle(s * 5, s * 5.4f, s * 2.6f, p.text());
                p.line(s * 5, s * 1.6f, s * 5, s * 9, s * .7f, p.text());
                p.line(s * 1.4f, s * 5.4f, s * 8.6f, s * 5.4f, s * .7f, p.text());
                p.circle(s * 4, s * 4.4f, s * .7f, p.surface());
                break;
            case "chess": p.write("♞\uFE0E", s * 5, s * 5, s * 7.5f, p.text()); break;
            case "mahjong":
                p.rect(s * 2.4f, s * 1.6f, s * 5.6f, s * 7.2f, s, 0xFF1E5B45);
                p.rect(s * 2.9f, s * 1.1f, s * 5.6f, s * 7.2f, s, 0xFFFFF9EA);
                p.write("中", s * 5.7f, s * 4.7f, s * 4, 0xFFC0262C);
                break;
            case "freecell": Cards.draw(p, 13, s * 2.4f, s * 1.3f, s * 5.2f, s * 7.4f, false); break;
            case "sokoban":
                p.rect(s * 4.4f, s * 3, s * 4.2f, s * 4.2f, s * .6f, 0xFFB7791F);
                p.frame(s * 5.2f, s * 3.8f, s * 2.6f, s * 2.6f, s * .3f, s * .35f, 0x66000000);
                p.circle(s * 2.6f, s * 5.1f, s * 1.3f, p.accent());
                break;
            case "hanoi":
                p.line(s * 5, s * 1.8f, s * 5, s * 8, s * .5f, p.muted());
                for (int i = 0; i < 3; i++) p.rect(s * (3.4f - i), s * (3.4f + i * 1.7f), s * (3.2f + i * 2), s * 1.4f, s * .7f, c[i]);
                break;
            case "slide":
                for (int i = 0; i < 3; i++) {
                    float x = s * (1.6f + i % 2 * 3.5f), y = s * (1.6f + i / 2 * 3.5f);
                    p.rect(x, y, s * 3.3f, s * 3.3f, s * .5f, p.surface());
                    p.write("" + (i + 1), x + s * 1.65f, y + s * 1.65f, s * 2.2f, p.text());
                }
                break;
            case "lights":
                for (int i = 0; i < 4; i++) p.rect(s * (1.6f + i % 2 * 3.6f), s * (1.6f + i / 2 * 3.6f), s * 3.2f, s * 3.2f, s * .7f, i == 2 ? p.line() : 0xFFFFD43B);
                break;
            case "kakuro":
                p.rect(s * 1.8f, s * 1.8f, s * 6.4f, s * 6.4f, s * .6f, p.surface());
                p.line(s * 1.8f, s * 1.8f, s * 8.2f, s * 8.2f, s * .3f, p.muted());
                p.write("16", s * 6.2f, s * 3.8f, s * 2.4f, p.text());
                p.write("7", s * 3.6f, s * 6.4f, s * 2.4f, p.text());
                break;
            case "hashi":
                p.line(s * 2.5f, s * 3, s * 7.5f, s * 3, s * .5f, p.text());
                p.line(s * 7.5f, s * 3, s * 7.5f, s * 7.5f, s * .5f, p.text());
                p.circle(s * 2.5f, s * 3, s * 1.4f, p.accent());
                p.circle(s * 7.5f, s * 3, s * 1.4f, p.accent());
                p.circle(s * 7.5f, s * 7.5f, s * 1.4f, p.accent());
                break;
            case "shikaku":
                p.frame(s * 1.6f, s * 1.6f, s * 4, s * 6.8f, s * .5f, s * .4f, c[1]);
                p.frame(s * 6, s * 1.6f, s * 2.4f, s * 3, s * .5f, s * .4f, c[2]);
                p.frame(s * 6, s * 5, s * 2.4f, s * 3.4f, s * .5f, s * .4f, c[3]);
                p.write("6", s * 3.6f, s * 5, s * 3, p.text());
                break;
            case "pong":
                p.rect(s * 2.5f, s * 1.6f, s * 4, s * .9f, s * .4f, p.danger());
                p.rect(s * 3.5f, s * 7.6f, s * 4, s * .9f, s * .4f, p.accent());
                p.circle(s * 5.6f, s * 4.8f, s * .9f, p.text());
                break;
            case "flappy":
                p.rect(s * 6.8f, s, s * 1.8f, s * 2.8f, s * .3f, c[2]);
                p.rect(s * 6.8f, s * 6.6f, s * 1.8f, s * 2.4f, s * .3f, c[2]);
                p.circle(s * 3.6f, s * 5, s * 1.8f, 0xFFFFD43B);
                p.circle(s * 4.3f, s * 4.4f, s * .4f, 0xFF111111);
                break;
            case "tower":
                for (int i = 0; i < 4; i++) p.rect(s * (1.8f + i % 2 * .6f + i * .2f), s * (7.2f - i * 1.6f), s * (6 - i * .5f), s * 1.4f, s * .3f, c[i]);
                break;
            case "reversi":
                for (int i = 0; i < 4; i++) p.circle(s * (3.2f + i % 2 * 3.6f), s * (3.2f + i / 2 * 3.6f), s * 1.6f, i == 0 || i == 3 ? 0xFF15161A : 0xFFF8F9FA);
                break;
            case "traffic":
                p.rect(s * 1.5f, s * 4, s * 4, s * 2, s * .6f, c[0]);
                p.rect(s * 6.2f, s * 1.5f, s * 2, s * 5, s * .6f, c[1]);
                p.rect(s * 2.5f, s * 6.8f, s * 5, s * 2, s * .6f, c[2]);
                break;
            case "echo":
                for (int i = 0; i < 4; i++) p.rect(s * (1.8f + i % 2 * 3.4f), s * (1.8f + i / 2 * 3.4f), s * 3, s * 3, s * .8f, c[i]);
                break;
            case "dots":
                p.rect(s * 2.5f, s * 2.5f, s * 2.5f, s * 2.5f, 0, (p.accent() & 0x00FFFFFF) | 0x88000000);
                p.line(s * 2.5f, s * 2.5f, s * 7.5f, s * 2.5f, s * .5f, p.text());
                p.line(s * 2.5f, s * 2.5f, s * 2.5f, s * 5, s * .5f, p.text());
                p.line(s * 2.5f, s * 5, s * 5, s * 5, s * .5f, p.text());
                p.line(s * 5, s * 2.5f, s * 5, s * 5, s * .5f, p.text());
                for (int i = 0; i < 9; i++) p.circle(s * (2.5f + i % 3 * 2.5f), s * (2.5f + i / 3 * 2.5f), s * .6f, p.text());
                break;
            case "invaders":
                for (int i = 0; i < 3; i++) p.rect(s * (1.6f + i * 2.5f), s * 2, s * 1.9f, s * 1.5f, s * .6f, c[i]);
                p.line(s * 5, s * 4.6f, s * 5, s * 5.6f, s * .4f, 0xFFFFD43B);
                p.poly(p.accent(), s * 5, s * 6, s * 7, s * 8.6f, s * 3, s * 8.6f);
                break;
            case "pegs":
                for (int i = 0; i < 8; i++) p.circle(s * (2.2f + i % 3 * 2.6f + i / 3 % 2 * 1.3f), s * (4 + i / 3 * 1.9f), s * .7f, i % 3 == 1 ? c[3] : c[8]);
                p.circle(s * 5, s * 1.9f, s * .9f, p.text());
                break;
            case "merge":
                for (int i = 0; i < 4; i++) p.rect(s * (1.8f + i % 2 * 3.4f), s * (1.8f + i / 2 * 3.4f), s * 3, s * 3, s * .6f, c[i == 3 ? 2 : 1]);
                p.line(s * 3.3f, s * 3.3f, s * 6.7f, s * 3.3f, s * .5f, 0xFFFFFFFF);
                p.line(s * 6.7f, s * 3.3f, s * 3.3f, s * 6.7f, s * .5f, 0xFFFFFFFF);
                break;
            case "fruit":
                p.circle(s * 4.2f, s * 5.8f, s * 3, c[0]);
                p.circle(s * 7.2f, s * 3.8f, s * 1.8f, c[3]);
                p.line(s * 4.2f, s * 2.9f, s * 5.2f, s * 1.6f, s * .5f, c[2]);
                break;
            case "bowling":
                for (int i = 0; i < 3; i++) p.circle(s * (3 + i * 2), s * (i == 1 ? 2.2f : 3.2f), s, 0xFFF8F9FA);
                p.circle(s * 5, s * 6.8f, s * 2.2f, c[8]);
                break;
            case "run":
                p.rect(s * 4.8f, s * 1.5f, s * .4f, s * 7, 0, p.muted());
                p.rect(s * 1.8f, s * 2.2f, s * 2.6f, s * 1.4f, s * .4f, p.danger());
                p.circle(s * 6.8f, s * 6.8f, s * 1.5f, p.accent());
                break;
            case "count": p.write("123", s * 5, s * 5, s * 4, p.text()); break;
            case "words":
                p.line(s * 2.8f, s * 2.8f, s * 7.2f, s * 7.2f, s * 2.4f, (p.accent() & 0x00FFFFFF) | 0x80000000);
                p.write("A", s * 2.8f, s * 2.8f, s * 3, p.text());
                p.write("B", s * 7.2f, s * 2.8f, s * 3, p.text());
                p.write("C", s * 5, s * 5, s * 3, p.text());
                p.write("D", s * 7.2f, s * 7.2f, s * 3, p.text());
                break;
            case "match":
                for (int i = 0; i < 4; i++) Shapes.draw(p, i, s * (3.2f + i % 2 * 3.6f), s * (3.2f + i / 2 * 3.6f), s * 1.5f);
                break;
            case "water":
                for (int i = 0; i < 3; i++) p.rect(s * (1.6f + i * 2.5f), s * (4 + i), s * 1.8f, s * (4.5f - i), s * .7f, c[i]);
                break;
            case "breakout":
                for (int i = 0; i < 6; i++) p.rect(s * (1.2f + i % 3 * 2.6f), s * (1.6f + i / 3 * 1.6f), s * 2.3f, s * 1.2f, s * .3f, c[i / 3]);
                p.circle(s * 5, s * 6.2f, s * .7f, p.text());
                p.rect(s * 3, s * 7.8f, s * 4, s * .9f, s * .4f, p.accent());
                break;
            case "snake":
                p.line(s * 2, s * 7.5f, s * 5.5f, s * 7.5f, s * 1.4f, c[2]);
                p.line(s * 5.5f, s * 7.5f, s * 5.5f, s * 3, s * 1.4f, c[2]);
                p.circle(s * 8, s * 3, s * .9f, c[0]);
                break;
            case "pointers":
                p.line(s * 2, s * 7.5f, s * 2, s * 3, s * .8f, p.text());
                p.line(s * 2, s * 3, s * 7, s * 3, s * .8f, p.text());
                p.poly(p.text(), s * 8.8f, s * 3, s * 6.6f, s * 1.6f, s * 6.6f, s * 4.4f);
                p.line(s * 8, s * 7, s * 5, s * 7, s * .8f, p.accent());
                p.poly(p.accent(), s * 3.4f, s * 7, s * 5.6f, s * 5.6f, s * 5.6f, s * 8.4f);
                break;
            case "memory":
                p.rect(s * 1.5f, s * 2, s * 3.2f, s * 6, s * .6f, p.accent());
                p.rect(s * 5.3f, s * 2, s * 3.2f, s * 6, s * .6f, p.surface());
                Shapes.draw(p, 4, s * 6.9f, s * 5, s * 1.2f);
                break;
            case "pool":
                p.circle(s * 4, s * 4, s * 2.3f, c[0]);
                p.circle(s * 4, s * 4, s * 1.1f, 0xFFFFFFFF);
                p.circle(s * 7.3f, s * 7.3f, s * 1.4f, p.text());
                break;
            case "hangman":
                p.line(s * 2, s * 8.5f, s * 2, s * 1.5f, s * .6f, p.text());
                p.line(s * 2, s * 1.5f, s * 6.5f, s * 1.5f, s * .6f, p.text());
                p.circle(s * 6.5f, s * 3.5f, s * 1.3f, p.accent());
                p.line(s * 6.5f, s * 4.5f, s * 6.5f, s * 7.5f, s * .6f, p.accent());
                break;
            case "numbers": p.write("3 7", s * 5, s * 5, s * 4.2f, p.text()); break;
            case "connect":
                p.line(s * 2.5f, s * 2.5f, s * 2.5f, s * 7.5f, s * 1.1f, c[0]);
                p.line(s * 2.5f, s * 7.5f, s * 7.5f, s * 7.5f, s * 1.1f, c[0]);
                p.circle(s * 2.5f, s * 2.5f, s * 1.2f, c[0]);
                p.circle(s * 7.5f, s * 7.5f, s * 1.2f, c[0]);
                p.circle(s * 7.5f, s * 2.5f, s * 1.2f, c[1]);
                p.circle(s * 5, s * 5, s * 1.2f, c[1]);
                break;
            case "twenty": p.write("2048", s * 5, s * 5, s * 3.6f, p.text()); break;
            default:
                int[] on = id.equals("nonogram") ? new int[]{0, 2, 4, 6, 8} : id.equals("tetris") ? new int[]{3, 4, 5, 7}
                        : id.equals("blocks") ? new int[]{0, 3, 6, 7, 8, 5} : new int[]{0, 1, 2, 5, 4, 3, 6};
                for (int i = 0; i < 9; i++) p.rect(s * (1.4f + i % 3 * 2.5f), s * (1.4f + i / 3 * 2.5f), s * 2.2f, s * 2.2f, s * .4f, p.surface());
                for (int i : on) {
                    p.rect(s * (1.4f + i % 3 * 2.5f), s * (1.4f + i / 3 * 2.5f), s * 2.2f, s * 2.2f, s * .4f,
                            id.equals("tetris") ? c[4] : id.equals("blocks") ? c[3] : p.accent());
                }
        }
    }
}
