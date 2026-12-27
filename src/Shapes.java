package com.butterflugel.gamepack;

final class Shapes {
    static void draw(Pen p, int kind, float x, float y, float r) {
        draw(p, kind, Game.PALETTE[kind % Game.PALETTE.length], x, y, r);
    }

    static void draw(Pen p, int kind, int color, float x, float y, float r) {
        switch (kind % 10) {
            case 0: p.circle(x, y, r, color); break;
            case 1: p.rect(x - r * .85f, y - r * .85f, r * 1.7f, r * 1.7f, r * .25f, color); break;
            case 2: p.poly(color, x, y - r, x + r, y + r * .8f, x - r, y + r * .8f); break;
            case 3: p.poly(color, x, y - r * 1.1f, x + r, y, x, y + r * 1.1f, x - r, y); break;
            case 4:
                p.poly(color, x, y - r, x + r * .3f, y - r * .3f, x + r, y - r * .2f, x + r * .45f, y + r * .3f,
                        x + r * .65f, y + r, x, y + r * .6f, x - r * .65f, y + r, x - r * .45f, y + r * .3f,
                        x - r, y - r * .2f, x - r * .3f, y - r * .3f);
                break;
            case 5: p.poly(color, x - r, y, x - r * .5f, y - r * .87f, x + r * .5f, y - r * .87f, x + r, y, x + r * .5f, y + r * .87f, x - r * .5f, y + r * .87f); break;
            case 6:
                p.rect(x - r * .35f, y - r, r * .7f, r * 2, r * .2f, color);
                p.rect(x - r, y - r * .35f, r * 2, r * .7f, r * .2f, color);
                break;
            case 7: p.poly(color, x - r, y - r * .8f, x + r, y - r * .8f, x, y + r); break;
            case 8:
                p.circle(x, y, r, color);
                p.circle(x, y, r * .45f, p.surface());
                break;
            default:
                p.line(x - r * .7f, y - r * .7f, x + r * .7f, y + r * .7f, r * .5f, color);
                p.line(x + r * .7f, y - r * .7f, x - r * .7f, y + r * .7f, r * .5f, color);
        }
    }
}
