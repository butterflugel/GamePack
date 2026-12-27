package com.butterflugel.gamepack;

final class Spin {
    static void roll(float[] v, float vx, float vy, float radius) {
        float speed = (float) Math.hypot(vx, vy);
        if (speed == 0) return;
        float ax = -vy / speed, ay = vx / speed, angle = speed / radius;
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle), dot = v[0] * ax + v[1] * ay;
        float cx = ay * v[2], cy = -ax * v[2], cz = ax * v[1] - ay * v[0];
        v[0] = v[0] * cos + cx * sin + ax * dot * (1 - cos);
        v[1] = v[1] * cos + cy * sin + ay * dot * (1 - cos);
        v[2] = v[2] * cos + cz * sin;
    }
}
