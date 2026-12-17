package com.yogijjeum.puzzle;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.yogijjeum.mode.GameMode;
import com.yogijjeum.region.RegionCatalog;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PuzzleServiceTest {

    private static final RegionCatalog catalog = new RegionCatalog();

    @Test
    void 오늘_문제는_하루에_한_번만_DB에서_읽는다() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-03T03:00:00Z"));
        Clock clock = new Clock() {
            public ZoneOffset getZone() { return ZoneOffset.UTC; }
            public Clock withZone(java.time.ZoneId zone) { return Clock.fixed(now.get(), zone); }
            public Instant instant() { return now.get(); }
        };
        DailyPuzzleRepository repository = mock(DailyPuzzleRepository.class);
        when(repository.findByModeAndPuzzleDate(eq(GameMode.DONG), any()))
                .thenAnswer(inv -> Optional.of(new DailyPuzzle(GameMode.DONG, inv.getArgument(1), 1, "1219032000")));
        AnswerSchedule schedule = mock(AnswerSchedule.class);
        PuzzleService service = new PuzzleService(new PuzzleCalendar(clock), catalog, repository, schedule);

        service.today(GameMode.DONG);
        service.guess(GameMode.DONG, "1111051500", false);
        service.giveUp(GameMode.DONG);
        verify(repository, times(1)).findByModeAndPuzzleDate(GameMode.DONG, LocalDate.of(2026, 12, 3));

        now.set(Instant.parse("2026-12-03T15:00:00Z")); // 한국 시간 다음날 0시
        service.today(GameMode.DONG);
        verify(repository, times(1)).findByModeAndPuzzleDate(GameMode.DONG, LocalDate.of(2026, 12, 4));
        verifyNoInteractions(schedule); // 저장된 답은 새 키가 있어도 다시 뽑지 않는다.
    }
}
