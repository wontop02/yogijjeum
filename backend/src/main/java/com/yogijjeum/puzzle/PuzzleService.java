package com.yogijjeum.puzzle;

import com.yogijjeum.global.BadRequestException;
import com.yogijjeum.mode.GameMode;
import com.yogijjeum.puzzle.dto.GuessResponse;
import com.yogijjeum.puzzle.dto.RegionResponse;
import com.yogijjeum.puzzle.dto.TodayPuzzleResponse;
import com.yogijjeum.region.Region;
import com.yogijjeum.region.RegionCatalog;
import com.yogijjeum.region.Regions;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class PuzzleService {

    private final PuzzleCalendar calendar;
    private final RegionCatalog catalog;
    private final DailyPuzzleRepository puzzleRepository;
    // 오늘 정답은 하루 동안 안 바뀌니 모드별로 기억해 두고, 날짜가 바뀌었을 때만 DB에 묻는다.
    // 요청마다 DB를 깨우지 않아야 Neon 무료 요금제의 DB가 쉬는 동안 잠들 수 있다.
    private final Map<GameMode, DailyPuzzle> todayCache = new ConcurrentHashMap<>();

    public PuzzleService(PuzzleCalendar calendar, RegionCatalog catalog, DailyPuzzleRepository puzzleRepository) {
        this.calendar = calendar;
        this.catalog = catalog;
        this.puzzleRepository = puzzleRepository;
        AnswerPicker.requireCoprime(AnswerPicker.DONG_STEP, catalog.dong().size());
    }

    public TodayPuzzleResponse today(GameMode mode) {
        DailyPuzzle puzzle = todayPuzzle(mode);
        int count = mode == GameMode.DONG ? catalog.dong().size() : catalog.worldCountries().size();
        return new TodayPuzzleResponse(mode.path(), puzzle.getPuzzleNumber(), puzzle.getPuzzleDate(), count);
    }

    /** @param guide 방향 가이드를 켜고 골랐으면 true. 틀렸을 때 정답 쪽 방위를 같이 준다 */
    public GuessResponse guess(GameMode mode, String regionCode, boolean guide) {
        DailyPuzzle puzzle = todayPuzzle(mode);
        Region answer = answerOf(puzzle);
        if (mode == GameMode.DONG) {
            Region guessed = find(catalog.dong(), regionCode);
            return puzzle.isAnswer(regionCode)
                    ? GuessResponse.correct(regionCode, RegionResponse.from(answer))
                    : GuessResponse.wrong(regionCode, guessed.distanceKmTo(answer), guide ? guessed.bearingTo(answer) : null);
        }
        return guessWorld(puzzle, answer, regionCode, guide);
    }

    public RegionResponse giveUp(GameMode mode) {
        return RegionResponse.from(answerOf(todayPuzzle(mode)));
    }

    /** 세계 모드: 나라 코드면 1단계, "나라:지역" 코드면 2단계 추측이다. */
    private GuessResponse guessWorld(DailyPuzzle puzzle, Region answer, String regionCode, boolean guide) {
        String answerCountry = RegionCatalog.countryOf(puzzle.getAnswerCode());
        if (regionCode.indexOf(':') < 0) {
            // 1단계: 고른 나라 중심점 → 정답 나라 중심점
            Region guessed = find(catalog.worldCountries(), regionCode);
            Region target = find(catalog.worldCountries(), answerCountry);
            return GuessResponse.country(regionCode, guessed.distanceKmTo(target), regionCode.equals(answerCountry),
                    guide ? guessed.bearingTo(target) : null);
        }
        if (!RegionCatalog.countryOf(regionCode).equals(answerCountry)) {
            throw new BadRequestException("정답 나라 안의 지역만 고를 수 있습니다: " + regionCode);
        }
        Region guessed = find(detailOf(answerCountry), regionCode);
        return puzzle.isAnswer(regionCode)
                ? GuessResponse.correct(regionCode, RegionResponse.from(answer))
                : GuessResponse.wrong(regionCode, guessed.distanceKmTo(answer), guide ? guessed.bearingTo(answer) : null);
    }

    private DailyPuzzle todayPuzzle(GameMode mode) {
        LocalDate today = calendar.today();
        DailyPuzzle cached = todayCache.get(mode);
        if (cached != null && cached.getPuzzleDate().equals(today)) {
            return cached;
        }
        DailyPuzzle puzzle = puzzleRepository.findByModeAndPuzzleDate(mode, today).orElseGet(() -> create(mode, today));
        todayCache.put(mode, puzzle);
        return puzzle;
    }

    private DailyPuzzle create(GameMode mode, LocalDate date) {
        DailyPuzzle puzzle = new DailyPuzzle(mode, date, calendar.puzzleNumber(mode, date),
                answerCodeFor(mode, calendar.dayIndex(mode, date)));
        try {
            return puzzleRepository.saveAndFlush(puzzle);
        } catch (DataIntegrityViolationException e) {
            // 동시에 들어온 다른 요청이 먼저 저장했으면 그걸 쓴다
            return puzzleRepository.findByModeAndPuzzleDate(mode, date).orElseThrow(() -> e);
        }
    }

    private String answerCodeFor(GameMode mode, long dayIndex) {
        if (mode == GameMode.DONG) {
            Regions dong = catalog.dong();
            return dong.get(AnswerPicker.pick(dayIndex, dong.size(), AnswerPicker.DONG_STEP, AnswerPicker.DONG_OFFSET)).code();
        }
        List<String> countries = catalog.worldAnswerCountries();
        // 나라마다 세부 지역 수만 보고 고른다 (목록은 고른 나라 것만 읽는다)
        int[] pick = AnswerPicker.pickWorld(dayIndex, countries.size(), i -> catalog.worldDetailSize(countries.get(i)));
        return detailOf(countries.get(pick[0])).get(pick[1]).code();
    }

    private Region answerOf(DailyPuzzle puzzle) {
        Regions regions = puzzle.getMode() == GameMode.DONG
                ? catalog.dong()
                : detailOf(RegionCatalog.countryOf(puzzle.getAnswerCode()));
        return regions.findByCode(puzzle.getAnswerCode())
                .orElseThrow(() -> new IllegalStateException("저장된 정답 코드가 지역 목록에 없습니다: " + puzzle.getAnswerCode()));
    }

    private Regions detailOf(String countryCode) {
        return catalog.worldDetail(countryCode)
                .orElseThrow(() -> new IllegalStateException("세부 지역이 없는 나라입니다: " + countryCode));
    }

    private static Region find(Regions regions, String code) {
        return regions.findByCode(code).orElseThrow(() -> new BadRequestException("없는 지역 코드입니다: " + code));
    }
}
