package com.yogijjeum.puzzle;

import com.yogijjeum.mode.GameMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/** 한국 시간 기준 "오늘"과 모드별 문제 번호를 정한다. 모드의 첫날이 1번 문제다. */
@Component
public class PuzzleCalendar {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final Clock clock;

    public PuzzleCalendar(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(KST));
    }

    /** 모드 첫날로부터 지난 날 수 (첫날이 0). */
    public long dayIndex(GameMode mode, LocalDate date) {
        return ChronoUnit.DAYS.between(mode.firstDay(), date);
    }

    public long puzzleNumber(GameMode mode, LocalDate date) {
        return dayIndex(mode, date) + 1;
    }
}
