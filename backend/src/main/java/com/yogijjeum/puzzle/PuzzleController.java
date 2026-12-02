package com.yogijjeum.puzzle;

import com.yogijjeum.puzzle.dto.GuessRequest;
import com.yogijjeum.puzzle.dto.GuessResponse;
import com.yogijjeum.puzzle.dto.RegionResponse;
import com.yogijjeum.puzzle.dto.TodayPuzzleResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/puzzles/today")
public class PuzzleController {

    private final PuzzleService puzzleService;

    public PuzzleController(PuzzleService puzzleService) {
        this.puzzleService = puzzleService;
    }

    @GetMapping
    public TodayPuzzleResponse today() {
        return puzzleService.today();
    }

    @PostMapping("/guesses")
    public GuessResponse guess(@Valid @RequestBody GuessRequest request) {
        return puzzleService.guess(request.regionCode());
    }

    @PostMapping("/give-up")
    public RegionResponse giveUp() {
        return puzzleService.giveUp();
    }
}
