package com.yogijjeum.puzzle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yogijjeum.mode.GameMode;
import com.yogijjeum.region.RegionCatalog;
import com.yogijjeum.region.Regions;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AnswerScheduleTest {

    private final RegionCatalog catalog = mock(RegionCatalog.class);
    private final DailyPuzzleRepository repository = mock(DailyPuzzleRepository.class);
    private final PuzzleCalendar calendar = new PuzzleCalendar(Clock.systemUTC());
    private final List<DailyPuzzle> stored = new ArrayList<>();
    private final AnswerSchedule schedule = new AnswerSchedule(new AnswerPicker(new byte[32]), catalog, calendar, repository);

    @BeforeEach
    void setUp() {
        when(repository.findByModeAndPuzzleDateBetween(any(), any(), any())).thenAnswer(inv -> {
            GameMode mode = inv.getArgument(0);
            LocalDate start = inv.getArgument(1);
            LocalDate end = inv.getArgument(2);
            return stored.stream().filter(p -> p.getMode() == mode
                    && !p.getPuzzleDate().isBefore(start) && !p.getPuzzleDate().isAfter(end)).toList();
        });
    }

    @Test
    void 동네는_이전_방식으로_저장한_답을_고정하고_3559일마다_모든_동을_한_번씩_고른다() {
        Regions dong = Regions.load("regions/dong.csv");
        when(catalog.dong()).thenReturn(dong);
        save(GameMode.DONG, 0, dong.get(523).code());
        save(GameMode.DONG, 2, dong.get((2 * 1297 + 523) % dong.size()).code());
        Set<String> answers = new HashSet<>();
        // 중간에 요청이 없던 날도 포함한 전체 순회를 확인한다.
        for (int day = 0; day < dong.size(); day++) {
            answers.add(schedule.answerFor(GameMode.DONG, GameMode.DONG.firstDay().plusDays(day)));
        }
        assertThat(answers).hasSize(3559);
        assertThat(schedule.answerFor(GameMode.DONG, GameMode.DONG.firstDay())).isEqualTo(dong.get(523).code());
    }

    @Test
    void 세계는_순회마다_모든_나라가_한_번씩_나오고_세부_지역도_한_바퀴_동안_겹치지_않는다() {
        List<String> countries = List.of("AAA", "BBB", "CCC");
        when(catalog.worldAnswerCountries()).thenReturn(countries);
        for (String country : countries) {
            Regions regions = mock(Regions.class);
            when(regions.size()).thenReturn(4);
            when(regions.codes()).thenReturn(List.of(country + ":0", country + ":1", country + ":2", country + ":3"));
            when(catalog.worldDetail(country)).thenReturn(java.util.Optional.of(regions));
        }
        // 기존 계산식으로 출제한 한 나라를 첫날에 고정한다.
        save(GameMode.WORLD, 0, "BBB:2");
        for (int detailCycle = 0; detailCycle < 2; detailCycle++) {
            Set<String> details = new HashSet<>();
            for (int round = detailCycle * 4; round < (detailCycle + 1) * 4; round++) {
                Set<String> seenCountries = new HashSet<>();
                for (int slot = 0; slot < countries.size(); slot++) {
                    int day = round * countries.size() + slot;
                    String answer = schedule.answerFor(GameMode.WORLD, GameMode.WORLD.firstDay().plusDays(day));
                    seenCountries.add(RegionCatalog.countryOf(answer));
                    details.add(answer);
                    if (day != 0) {
                        save(GameMode.WORLD, day, answer);
                    }
                }
                assertThat(seenCountries).containsExactlyInAnyOrderElementsOf(countries);
            }
            assertThat(details).hasSize(12);
        }
        assertThat(schedule.answerFor(GameMode.WORLD, GameMode.WORLD.firstDay())).isEqualTo("BBB:2");
    }

    @Test
    void 세계_나라_목록은_183개_순회를_유지한다() {
        RegionCatalog actual = new RegionCatalog();
        when(catalog.worldAnswerCountries()).thenReturn(actual.worldAnswerCountries());
        for (String country : actual.worldAnswerCountries()) {
            Regions details = mock(Regions.class);
            when(details.size()).thenReturn(1);
            when(details.codes()).thenReturn(List.of(country + ":test"));
            when(catalog.worldDetail(country)).thenReturn(java.util.Optional.of(details));
        }
        Set<String> countries = new HashSet<>();
        for (int day = 0; day < 183; day++) {
            String answer = schedule.answerFor(GameMode.WORLD, GameMode.WORLD.firstDay().plusDays(day));
            countries.add(RegionCatalog.countryOf(answer));
        }
        assertThat(countries).hasSize(183);
    }

    private void save(GameMode mode, long day, String answer) {
        stored.add(new DailyPuzzle(mode, mode.firstDay().plusDays(day), day + 1, answer));
    }
}
