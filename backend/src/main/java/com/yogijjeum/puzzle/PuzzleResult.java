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
import java.time.Instant;
import java.time.LocalDate;

/** 한 브라우저가 그날 문제를 몇 번 만에 찾았는지. 순위를 매길 때 쓴다 (결정 014). */
@Entity
@Table(name = "puzzle_result", uniqueConstraints = {
        @UniqueConstraint(name = "uk_puzzle_result_player", columnNames = {"mode", "puzzle_date", "player_id"}),
})
public class PuzzleResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GameMode mode;

    @Column(nullable = false)
    private LocalDate puzzleDate;

    @Column(nullable = false, length = 64)
    private String playerId;

    @Column(nullable = false)
    private int guesses;

    @Column(nullable = false)
    private int guideUses;

    @Column(nullable = false)
    private Instant createdAt;

    protected PuzzleResult() {
    }

    public PuzzleResult(GameMode mode, LocalDate puzzleDate, String playerId, int guesses, int guideUses, Instant createdAt) {
        this.mode = mode;
        this.puzzleDate = puzzleDate;
        this.playerId = playerId;
        this.guesses = guesses;
        this.guideUses = guideUses;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public GameMode getMode() {
        return mode;
    }

    public LocalDate getPuzzleDate() {
        return puzzleDate;
    }

    public String getPlayerId() {
        return playerId;
    }

    public int getGuesses() {
        return guesses;
    }

    public int getGuideUses() {
        return guideUses;
    }
}
