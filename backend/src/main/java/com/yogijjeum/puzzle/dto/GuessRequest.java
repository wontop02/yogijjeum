package com.yogijjeum.puzzle.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * @param guide 방향 가이드를 켜고 골랐는지. true 면 응답에 정답 쪽 방위(bearing)를 같이 준다. 안 보내면 false
 */
public record GuessRequest(@NotBlank(message = "지역 코드를 보내 주세요.") String regionCode, Boolean guide) {

    public boolean wantsDirection() {
        return Boolean.TRUE.equals(guide);
    }
}
