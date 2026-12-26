package com.butterflugel.gamepack;

final class Grid {
    final float left, top, cell;
    final int cols, rows;

    Grid(float w, float h, int cols, int rows) {
        this.cols = cols;
        this.rows = rows;
        cell = Math.min(w / cols, h / rows);
        left = (w - cell * cols) / 2;
        top = (h - cell * rows) / 2;
    }

    float x(int col) { return left + col * cell; }

    float y(int row) { return top + row * cell; }

    int at(float px, float py) {
        int c = (int) Math.floor((px - left) / cell), r = (int) Math.floor((py - top) / cell);
        return c < 0 || r < 0 || c >= cols || r >= rows ? -1 : r * cols + c;
    }
}
