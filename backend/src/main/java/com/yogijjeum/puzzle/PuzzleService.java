package com.yogijjeum.puzzle;

import com.yogijjeum.global.BadRequestException;
import com.yogijjeum.puzzle.dto.GuessResponse;
import com.yogijjeum.puzzle.dto.RegionResponse;
import com.yogijjeum.puzzle.dto.TodayPuzzleResponse;
import com.yogijjeum.region.Region;
import com.yogijjeum.region.RegionRegistry;
import java.time.LocalDate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class PuzzleService {

    private final PuzzleCalendar calendar;
    private final RegionRegistry regions;
    private final DailyPuzzleRepository puzzleRepository;

    public PuzzleService(PuzzleCalendar calendar, RegionRegistry regions, DailyPuzzleRepository puzzleRepository) {
        this.calendar = calendar;
        this.regions = regions;
        this.puzzleRepository = puzzleRepository;
    }

    public TodayPuzzleResponse today() {
        DailyPuzzle puzzle = todayPuzzle();
        return new TodayPuzzleResponse(puzzle.getPuzzleNumber(), puzzle.getPuzzleDate(), regions.size());
    }

    public GuessResponse guess(String regionCode) {
        Region guessed = regions.findByCode(regionCode)
                .orElseThrow(() -> new BadRequestException("없는 행정동 코드입니다: " + regionCode));
        DailyPuzzle puzzle = todayPuzzle();
        Region answer = answerOf(puzzle);
        if (puzzle.isAnswer(regionCode)) {
            return GuessResponse.correct(guessed.code(), RegionResponse.from(answer));
        }
        return GuessResponse.wrong(guessed.code(), guessed.distanceKmTo(answer));
    }

    public RegionResponse giveUp() {
        return RegionResponse.from(answerOf(todayPuzzle()));
    }

    private DailyPuzzle todayPuzzle() {
        LocalDate today = calendar.today();
        return puzzleRepository.findByPuzzleDate(today).orElseGet(() -> create(today));
    }

    private DailyPuzzle create(LocalDate date) {
        int index = AnswerPicker.pick(calendar.dayIndex(date), regions.size());
        DailyPuzzle puzzle = new DailyPuzzle(date, calendar.puzzleNumber(date), regions.get(index).code());
        try {
            return puzzleRepository.saveAndFlush(puzzle);
        } catch (DataIntegrityViolationException e) {
            // 동시에 들어온 다른 요청이 먼저 저장했으면 그걸 쓴다
            return puzzleRepository.findByPuzzleDate(date).orElseThrow(() -> e);
        }
    }

    private Region answerOf(DailyPuzzle puzzle) {
        return regions.findByCode(puzzle.getAnswerCode())
                .orElseThrow(() -> new IllegalStateException("저장된 정답 코드가 동 목록에 없습니다: " + puzzle.getAnswerCode()));
    }
}
