package com.yogijjeum.puzzle;

import com.yogijjeum.mode.GameMode;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyPuzzleRepository extends JpaRepository<DailyPuzzle, Long> {

    Optional<DailyPuzzle> findByModeAndPuzzleDate(GameMode mode, LocalDate puzzleDate);
}
