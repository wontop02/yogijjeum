package com.yogijjeum.puzzle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDate;

/**
 * 날짜별로 확정된 정답. 처음 요청이 온 날 한 번 정해서 저장해 두면,
 * 나중에 동 데이터나 공식이 바뀌어도 이미 나간 문제의 정답은 바뀌지 않는다.
 */
@Entity
public class DailyPuzzle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate puzzleDate;

    @Column(nullable = false, unique = true)
    private long puzzleNumber;

    @Column(nullable = false, length = 10)
    private String answerCode;

    protected DailyPuzzle() {
    }

    public DailyPuzzle(LocalDate puzzleDate, long puzzleNumber, String answerCode) {
        this.puzzleDate = puzzleDate;
        this.puzzleNumber = puzzleNumber;
        this.answerCode = answerCode;
    }

    public boolean isAnswer(String regionCode) {
        return answerCode.equals(regionCode);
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
