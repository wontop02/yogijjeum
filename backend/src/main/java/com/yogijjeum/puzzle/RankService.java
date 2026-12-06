package com.yogijjeum.puzzle;

import com.yogijjeum.global.BadRequestException;
import com.yogijjeum.mode.GameMode;
import com.yogijjeum.puzzle.dto.RankResponse;
import com.yogijjeum.puzzle.dto.ResultRequest;
import com.yogijjeum.puzzle.dto.TodayPuzzleResponse;
import java.time.Clock;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * 정답을 찾은 결과를 남기고 오늘 순위를 알려 준다 (결정 014).
 * 시도가 적을수록, 같으면 방향 가이드를 덜 쓸수록 앞이다. 지금까지 찾은 모두와 비교해서,
 * 나중에 더 잘한 사람이 들어오면 순위가 내려간다. 화면은 열 때마다 다시 물어 지금 순위를 보여 준다.
 */
@Service
public class RankService {

    private final PuzzleService puzzleService;
    private final PuzzleResultRepository resultRepository;
    private final Clock clock;

    public RankService(PuzzleService puzzleService, PuzzleResultRepository resultRepository, Clock clock) {
        this.puzzleService = puzzleService;
        this.resultRepository = resultRepository;
        this.clock = clock;
    }

    public RankResponse submit(GameMode mode, ResultRequest request) {
        TodayPuzzleResponse today = puzzleService.today(mode);
        if (request.number() != today.number()) {
            throw new BadRequestException("오늘 문제가 아닙니다: " + request.number());
        }
        if (request.guideUses() > request.guesses()) {
            throw new BadRequestException("방향 가이드 횟수가 추측 수보다 많습니다.");
        }
        // 같은 브라우저가 다시 보내면(다시 열 때마다) 처음 남긴 기록으로 지금 순위를 답한다
        PuzzleResult mine = resultRepository.findByModeAndPuzzleDateAndPlayerId(mode, today.date(), request.playerId())
                .orElseGet(() -> save(new PuzzleResult(mode, today.date(), request.playerId(),
                        request.guesses(), request.guideUses(), clock.instant())));
        long better = resultRepository.countBetter(mode, today.date(), mine.getGuesses(), mine.getGuideUses());
        long same = resultRepository.countSameExcept(mode, today.date(), mine.getId(), mine.getGuesses(), mine.getGuideUses());
        long solved = resultRepository.countByModeAndPuzzleDate(mode, today.date());
        return new RankResponse(better + 1, same > 0, solved);
    }

    private PuzzleResult save(PuzzleResult result) {
        try {
            return resultRepository.saveAndFlush(result);
        } catch (DataIntegrityViolationException e) {
            // 같은 브라우저의 요청이 동시에 두 번 들어와 먼저 저장된 게 있으면 그걸 쓴다
            return resultRepository.findByModeAndPuzzleDateAndPlayerId(result.getMode(), result.getPuzzleDate(), result.getPlayerId())
                    .orElseThrow(() -> e);
        }
    }
}
