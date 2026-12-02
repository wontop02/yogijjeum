package com.yogijjeum.puzzle;

import com.yogijjeum.mode.GameMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;

/**
 * 모드·날짜별로 확정된 정답. 처음 요청이 온 날 한 번 정해서 저장해 두면,
 * 나중에 지역 데이터나 공식이 바뀌어도 이미 나간 문제의 정답은 바뀌지 않는다.
 * 테이블은 Flyway(db/migration)로 만든다.
 */
@Entity
@Table(name = "daily_puzzle", uniqueConstraints = {
        @UniqueConstraint(name = "uk_daily_puzzle_mode_date", columnNames = {"mode", "puzzle_date"}),
        @UniqueConstraint(name = "uk_daily_puzzle_mode_number", columnNames = {"mode", "puzzle_number"}),
})
public class DailyPuzzle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GameMode mode;

    @Column(nullable = false)
    private LocalDate puzzleDate;

    @Column(nullable = false)
    private long puzzleNumber;

    @Column(nullable = false, length = 64)
    private String answerCode;

    protected DailyPuzzle() {
    }

    public DailyPuzzle(GameMode mode, LocalDate puzzleDate, long puzzleNumber, String answerCode) {
        this.mode = mode;
        this.puzzleDate = puzzleDate;
        this.puzzleNumber = puzzleNumber;
        this.answerCode = answerCode;
    }

    public boolean isAnswer(String regionCode) {
        return answerCode.equals(regionCode);
    }

    public GameMode getMode() {
        return mode;
    }

    public LocalDate getPuzzleDate() {
        return puzzleDate;
    }

    public long getPuzzleNumber() {
        return puzzleNumber;
    }

    public String getAnswerCode() {
        return answerCode;
    }
}
