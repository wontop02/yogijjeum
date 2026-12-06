package com.yogijjeum.puzzle;

import com.yogijjeum.mode.GameMode;
import com.yogijjeum.puzzle.dto.GuessRequest;
import com.yogijjeum.puzzle.dto.GuessResponse;
import com.yogijjeum.puzzle.dto.RankResponse;
import com.yogijjeum.puzzle.dto.RegionResponse;
import com.yogijjeum.puzzle.dto.ResultRequest;
import com.yogijjeum.puzzle.dto.TodayPuzzleResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/puzzles/{mode}/today")
public class PuzzleController {

    private final PuzzleService puzzleService;
    private final RankService rankService;

    public PuzzleController(PuzzleService puzzleService, RankService rankService) {
        this.puzzleService = puzzleService;
        this.rankService = rankService;
    }

    @GetMapping
    public TodayPuzzleResponse today(@PathVariable String mode) {
        return puzzleService.today(GameMode.fromPath(mode));
    }

    @PostMapping("/guesses")
    public GuessResponse guess(@PathVariable String mode, @Valid @RequestBody GuessRequest request) {
        return puzzleService.guess(GameMode.fromPath(mode), request.regionCode(), request.wantsDirection());
    }

    @PostMapping("/give-up")
    public RegionResponse giveUp(@PathVariable String mode) {
        return puzzleService.giveUp(GameMode.fromPath(mode));
    }

    /** 정답을 찾으면 보낸다. 오늘 순위를 돌려준다 (결정 014) */
    @PostMapping("/results")
    public RankResponse result(@PathVariable String mode, @Valid @RequestBody ResultRequest request) {
        return rankService.submit(GameMode.fromPath(mode), request);
    }
}
