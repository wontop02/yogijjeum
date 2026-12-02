package com.yogijjeum.puzzle;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyPuzzleRepository extends JpaRepository<DailyPuzzle, Long> {

    Optional<DailyPuzzle> findByPuzzleDate(LocalDate puzzleDate);
}
