package com.yogijjeum.puzzle.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 정답을 찾은 결과. 브라우저가 센 값을 그대로 받는다 (결정 014: 익명이라 서버가 세도 막을 수 없다).
 *
 * @param playerId  브라우저가 만든 무작위 번호
 * @param number    문제 번호. 자정을 넘겨 어제 문제 결과를 보내면 오늘 순위에 안 섞이게 확인한다
 * @param guesses   정답을 고른 것까지 센 추측 수
 * @param guideUses 방향 가이드를 켜고 고른 추측 수
 */
public record ResultRequest(
        @NotNull(message = "기기 번호를 보내 주세요.")
        @Pattern(regexp = "[A-Za-z0-9-]{8,64}", message = "기기 번호가 올바르지 않습니다.") String playerId,
        @NotNull(message = "문제 번호를 보내 주세요.") Long number,
        @NotNull(message = "추측 수를 보내 주세요.") @Min(value = 1, message = "추측 수가 올바르지 않습니다.")
        @Max(value = 10000, message = "추측 수가 올바르지 않습니다.") Integer guesses,
        @NotNull(message = "방향 가이드 횟수를 보내 주세요.") @Min(value = 0, message = "방향 가이드 횟수가 올바르지 않습니다.")
        Integer guideUses) {
}
