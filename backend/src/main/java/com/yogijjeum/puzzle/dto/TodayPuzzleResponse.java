package com.yogijjeum.puzzle.dto;

import java.time.LocalDate;

/** 오늘 문제 정보. 정답은 담지 않는다. */
public record TodayPuzzleResponse(String mode, long number, LocalDate date, int regionCount) {
}
