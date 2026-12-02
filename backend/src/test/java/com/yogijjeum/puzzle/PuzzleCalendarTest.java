package com.yogijjeum.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class PuzzleCalendarTest {

    private static PuzzleCalendar at(String instant) {
        return new PuzzleCalendar(Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    @Test
    void 첫날은_1번_문제다() {
        PuzzleCalendar calendar = at("2026-12-02T03:00:00Z");

        assertThat(calendar.today()).isEqualTo(LocalDate.of(2026, 12, 2));
        assertThat(calendar.puzzleNumber(calendar.today())).isEqualTo(1);
    }

    @Test
    void 한국_시간_자정이_지나면_다음_문제로_넘어간다() {
        PuzzleCalendar before = at("2026-12-02T14:59:59Z"); // KST 23:59:59
        PuzzleCalendar after = at("2026-12-02T15:00:00Z");  // KST 다음날 00:00

        assertThat(before.puzzleNumber(before.today())).isEqualTo(1);
        assertThat(after.puzzleNumber(after.today())).isEqualTo(2);
    }
}
