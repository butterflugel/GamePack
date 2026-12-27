package com.butterflugel.gamepack;

interface Pen {
    int text();
    int muted();
    int line();
    int accent();
    int surface();
    int back();
    int danger();
    void rect(float x, float y, float w, float h, float radius, int color);
    void frame(float x, float y, float w, float h, float radius, float width, int color);
    void circle(float x, float y, float r, int color);
    void line(float x1, float y1, float x2, float y2, float width, int color);
    void poly(int color, float... points);
    void sphere(float x, float y, float r, int color);
    void gloss(float x, float y, float r);
    void write(String value, float x, float y, float size, int color);
}
