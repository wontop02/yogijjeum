package com.yogijjeum.puzzle;

import com.yogijjeum.mode.GameMode;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PuzzleResultRepository extends JpaRepository<PuzzleResult, Long> {

    Optional<PuzzleResult> findByModeAndPuzzleDateAndPlayerId(GameMode mode, LocalDate puzzleDate, String playerId);

    /** 이 기록까지(먼저 들어온 것 + 자기) 찾은 사람 수 */
    long countByModeAndPuzzleDateAndIdLessThanEqual(GameMode mode, LocalDate puzzleDate, Long id);

    /** id 보다 먼저 들어온 기록 가운데 더 잘한 것: 시도가 적거나, 같으면 방향 가이드를 덜 쓴 것 */
    @Query("""
            select count(r) from PuzzleResult r
            where r.mode = :mode and r.puzzleDate = :date and r.id < :id
              and (r.guesses < :guesses or (r.guesses = :guesses and r.guideUses < :guideUses))
            """)
    long countBetterBefore(@Param("mode") GameMode mode, @Param("date") LocalDate date, @Param("id") Long id,
                           @Param("guesses") int guesses, @Param("guideUses") int guideUses);

    /** id 보다 먼저 들어온 기록 가운데 시도·가이드 횟수가 똑같은 것 (공동 순위) */
    @Query("""
            select count(r) from PuzzleResult r
            where r.mode = :mode and r.puzzleDate = :date and r.id < :id
              and r.guesses = :guesses and r.guideUses = :guideUses
            """)
    long countSameBefore(@Param("mode") GameMode mode, @Param("date") LocalDate date, @Param("id") Long id,
                         @Param("guesses") int guesses, @Param("guideUses") int guideUses);
}
