package com.yogijjeum.puzzle;

import com.yogijjeum.mode.GameMode;
import com.yogijjeum.region.RegionCatalog;
import com.yogijjeum.region.Regions;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 이미 출제한 날짜를 고정해 새 선택 방식으로 바꿔도 순회 안에서 정답이 겹치지 않게 한다. */
@Component
public class AnswerSchedule {

    private final AnswerPicker picker;
    private final RegionCatalog catalog;
    private final PuzzleCalendar calendar;
    private final DailyPuzzleRepository repository;

    public AnswerSchedule(AnswerPicker picker, RegionCatalog catalog, PuzzleCalendar calendar,
                          DailyPuzzleRepository repository) {
        this.picker = picker;
        this.catalog = catalog;
        this.calendar = calendar;
        this.repository = repository;
    }

    public String answerFor(GameMode mode, LocalDate date) {
        long day = calendar.dayIndex(mode, date);
        if (mode == GameMode.DONG) {
            List<String> codes = catalog.dong().codes();
            long cycle = Math.floorDiv(day, codes.size());
            long firstDay = cycle * codes.size();
            Map<Integer, String> fixed = new HashMap<>();
            for (DailyPuzzle puzzle : history(mode, firstDay, firstDay + codes.size() - 1)) {
                pin(fixed, (int) Math.floorMod(calendar.dayIndex(mode, puzzle.getPuzzleDate()), codes.size()),
                        puzzle.getAnswerCode());
            }
            return picker.pick("dong", cycle, (int) Math.floorMod(day, codes.size()), codes, fixed);
        }
        return worldAnswer(day);
    }

    private String worldAnswer(long day) {
        List<String> countries = catalog.worldAnswerCountries();
        int countryCount = countries.size();
        long round = Math.floorDiv(day, countryCount);
        long firstDay = round * countryCount;
        Map<Integer, String> fixedCountries = new HashMap<>();
        for (DailyPuzzle puzzle : history(GameMode.WORLD, firstDay, firstDay + countryCount - 1)) {
            int slot = (int) Math.floorMod(calendar.dayIndex(GameMode.WORLD, puzzle.getPuzzleDate()), countryCount);
            pin(fixedCountries, slot, RegionCatalog.countryOf(puzzle.getAnswerCode()));
        }
        String country = picker.pick("world-countries", round, (int) Math.floorMod(day, countryCount),
                countries, fixedCountries);

        // 나라 전체의 세부 지역을 올리지 않고 오늘 고른 나라만 읽는다.
        Regions details = catalog.worldDetail(country)
                .orElseThrow(() -> new IllegalStateException("정답 나라의 세부 지역이 없습니다."));
        long detailCycle = Math.floorDiv(round, details.size());
        long firstRound = detailCycle * details.size();
        Map<Integer, String> fixedDetails = new HashMap<>();
        for (DailyPuzzle puzzle : history(GameMode.WORLD, firstRound * countryCount,
                (firstRound + details.size()) * countryCount - 1)) {
            if (RegionCatalog.countryOf(puzzle.getAnswerCode()).equals(country)) {
                long previousRound = Math.floorDiv(calendar.dayIndex(GameMode.WORLD, puzzle.getPuzzleDate()), countryCount);
                pin(fixedDetails, (int) Math.floorMod(previousRound, details.size()), puzzle.getAnswerCode());
            }
        }
        return picker.pick("world-details/" + country, detailCycle, (int) Math.floorMod(round, details.size()),
                details.codes(), fixedDetails);
    }

    private List<DailyPuzzle> history(GameMode mode, long firstDay, long lastDay) {
        return repository.findByModeAndPuzzleDateBetween(mode,
                mode.firstDay().plusDays(firstDay), mode.firstDay().plusDays(lastDay));
    }

    private static void pin(Map<Integer, String> fixed, int slot, String answer) {
        String previous = fixed.putIfAbsent(slot, answer);
        if (previous != null && !previous.equals(answer)) {
            throw new IllegalStateException("같은 순회 위치에 서로 다른 정답이 저장되어 있습니다.");
        }
    }
}
