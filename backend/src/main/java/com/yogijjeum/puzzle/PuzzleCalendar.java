package com.yogijjeum.puzzle;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/**
 * 한국 시간 기준 "오늘"과 문제 번호를 정한다. 2026-12-02 가 1번 문제다.
 */
@Component
public class PuzzleCalendar {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");
    static final LocalDate FIRST_DAY = LocalDate.of(2026, 12, 2);

    private final Clock clock;

    public PuzzleCalendar(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(KST));
    }

    /** 1번 문제 날짜로부터 지난 날 수 (1번 문제 날이 0). */
    public long dayIndex(LocalDate date) {
        return ChronoUnit.DAYS.between(FIRST_DAY, date);
    }

    public long puzzleNumber(LocalDate date) {
        return dayIndex(date) + 1;
    }
}
