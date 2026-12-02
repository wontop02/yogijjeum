package com.yogijjeum.puzzle.dto;

import jakarta.validation.constraints.NotBlank;

public record GuessRequest(@NotBlank(message = "행정동 코드를 보내 주세요.") String regionCode) {
}
