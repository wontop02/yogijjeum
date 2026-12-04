package com.yogijjeum.puzzle.dto;

/**
 * 추측 결과. 거리(km)는 고른 곳의 중심점에서 정답 중심점까지다.
 * 세계 모드 1단계는 고른 나라 중심점에서 정답 나라 중심점까지라서, 정답 나라를 고르면 0이다.
 *
 * @param correct        정답 지역을 맞혔는지 (게임 끝)
 * @param countryCorrect 세계 모드 1단계에서 정답 나라를 맞혔는지. 동네 모드와 2단계에서는 null
 * @param answer         맞혔을 때만 채워지는 정답 지역
 * @param bearing        방향 가이드를 켜고 골랐을 때만 채워지는, 고른 곳에서 본 정답 쪽 방위
 *                       (북쪽에서 시계 방향, 0·45·…·315 도의 8방향). 맞혔거나 정답 나라를 골랐으면 null
 */
public record GuessResponse(String regionCode, double distanceKm, boolean correct, Boolean countryCorrect,
                            RegionResponse answer, Integer bearing) {

    public static GuessResponse correct(String regionCode, RegionResponse answer) {
        return new GuessResponse(regionCode, 0, true, null, answer, null);
    }

    public static GuessResponse wrong(String regionCode, double distanceKm, Double bearing) {
        return new GuessResponse(regionCode, round(distanceKm), false, null, null, degrees(bearing));
    }

    public static GuessResponse country(String countryCode, double distanceKm, boolean countryCorrect, Double bearing) {
        return new GuessResponse(countryCode, round(distanceKm), false, countryCorrect, null,
                countryCorrect ? null : degrees(bearing));
    }

    // 정확한 각도는 주지 않고 가까운 8방향(45도 단위)으로 반올림한다
    private static Integer degrees(Double bearing) {
        return bearing == null ? null : (int) Math.floorMod(Math.round(bearing / 45) * 45, 360L);
    }

    private static double round(double km) {
        return Math.round(km * 1000) / 1000.0;
    }
}
