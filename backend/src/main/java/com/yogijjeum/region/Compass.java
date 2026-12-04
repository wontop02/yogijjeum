package com.yogijjeum.region;

/** 8방향. 방향 가이드에서 고른 곳 → 정답 쪽을 이걸로만 알려 준다 (정확한 각도는 주지 않는다). */
public enum Compass {
    N, NE, E, SE, S, SW, W, NW;

    /** 북쪽에서 시계 방향으로 잰 각도(도)를 가장 가까운 8방향으로 바꾼다. */
    public static Compass of(double bearingDegrees) {
        int index = (int) Math.round(bearingDegrees / 45.0);
        return values()[Math.floorMod(index, 8)];
    }
}
