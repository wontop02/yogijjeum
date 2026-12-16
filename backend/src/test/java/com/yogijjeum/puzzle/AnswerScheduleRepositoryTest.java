package com.yogijjeum.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.yogijjeum.mode.GameMode;
import com.yogijjeum.region.RegionCatalog;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:answer-schedule;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
class AnswerScheduleRepositoryTest {

    @Autowired
    DailyPuzzleRepository repository;

    @Autowired
    RegionCatalog catalog;

    @BeforeEach
    void clear() {
        repository.deleteAll();
    }

    @Test
    void 실제_DB에서_양끝_날짜를_포함해_모드별_순회_기록만_읽는다() {
        LocalDate first = GameMode.DONG.firstDay();
        save(GameMode.DONG, first.minusDays(1), "before");
        save(GameMode.DONG, first, "first");
        save(GameMode.DONG, first.plusDays(2), "last");
        save(GameMode.DONG, first.plusDays(3), "after");
        save(GameMode.WORLD, first, "other-mode");

        assertThat(repository.findByModeAndPuzzleDateBetween(GameMode.DONG, first, first.plusDays(2)))
                .extracting(DailyPuzzle::getAnswerCode).containsExactlyInAnyOrder("first", "last");
    }

    @Test
    void 재시작한_선택기도_기존_DB의_답과_그_이후_순서를_유지한다() {
        LocalDate first = GameMode.DONG.firstDay();
        String oldAnswer = catalog.dong().get(523).code();
        save(GameMode.DONG, first, oldAnswer);
        PuzzleCalendar calendar = new PuzzleCalendar(Clock.systemUTC());
        AnswerSchedule original = new AnswerSchedule(new AnswerPicker(new byte[32]), catalog, calendar, repository);
        String next = original.answerFor(GameMode.DONG, first.plusDays(1));
        String following = original.answerFor(GameMode.DONG, first.plusDays(2));
        save(GameMode.DONG, first.plusDays(1), next);

        AnswerSchedule restarted = new AnswerSchedule(new AnswerPicker(new byte[32]), catalog, calendar, repository);
        assertThat(restarted.answerFor(GameMode.DONG, first)).isEqualTo(oldAnswer);
        assertThat(restarted.answerFor(GameMode.DONG, first.plusDays(1))).isEqualTo(next).isNotEqualTo(oldAnswer);
        assertThat(restarted.answerFor(GameMode.DONG, first.plusDays(2))).isEqualTo(following);
        assertThat(repository.findByModeAndPuzzleDate(GameMode.DONG, first).orElseThrow().getAnswerCode())
                .isEqualTo(oldAnswer);
    }

    private void save(GameMode mode, LocalDate date, String answer) {
        long number = java.time.temporal.ChronoUnit.DAYS.between(mode.firstDay(), date) + 1;
        repository.saveAndFlush(new DailyPuzzle(mode, date, number, answer));
    }
}
