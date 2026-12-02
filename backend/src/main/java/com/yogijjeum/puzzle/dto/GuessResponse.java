package com.yogijjeum.puzzle.dto;

/**
 * 추측 결과. 거리(km)는 고른 동 중심에서 정답 동 중심까지다.
 * 정답을 맞혔을 때만 answer 가 채워진다.
 */
public record GuessResponse(String regionCode, double distanceKm, boolean correct, RegionResponse answer) {

    public static GuessResponse correct(String regionCode, RegionResponse answer) {
        return new GuessResponse(regionCode, 0, true, answer);
    }

    public static GuessResponse wrong(String regionCode, double distanceKm) {
        return new GuessResponse(regionCode, Math.round(distanceKm * 1000) / 1000.0, false, null);
    }
}
