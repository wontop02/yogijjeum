package com.yogijjeum.puzzle.dto;

/**
 * 추측 결과. 거리(km)는 고른 곳의 중심점에서 정답 중심점까지다.
 * 세계 모드 1단계는 고른 나라 중심점에서 정답 나라 중심점까지라서, 정답 나라를 고르면 0이다.
 *
 * @param correct        정답 지역을 맞혔는지 (게임 끝)
 * @param countryCorrect 세계 모드 1단계에서 정답 나라를 맞혔는지. 동네 모드와 2단계에서는 null
 * @param answer         맞혔을 때만 채워지는 정답 지역
 */
public record GuessResponse(String regionCode, double distanceKm, boolean correct, Boolean countryCorrect,
                            RegionResponse answer) {

    public static GuessResponse correct(String regionCode, RegionResponse answer) {
        return new GuessResponse(regionCode, 0, true, null, answer);
    }

    public static GuessResponse wrong(String regionCode, double distanceKm) {
        return new GuessResponse(regionCode, round(distanceKm), false, null, null);
    }

    public static GuessResponse country(String countryCode, double distanceKm, boolean countryCorrect) {
        return new GuessResponse(countryCode, round(distanceKm), false, countryCorrect, null);
    }

    private static double round(double km) {
        return Math.round(km * 1000) / 1000.0;
    }
}
