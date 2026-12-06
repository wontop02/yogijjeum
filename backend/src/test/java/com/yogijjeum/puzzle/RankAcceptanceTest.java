package com.yogijjeum.puzzle;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RankAcceptanceTest {

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-03T03:00:00Z"), ZoneOffset.UTC); // 두 모드 모두 1번 문제
        }
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    PuzzleResultRepository resultRepository;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        resultRepository.deleteAll();
    }

    private static ValidatableResponse submit(String mode, String player, long number, int guesses, int guideUses) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("playerId", player, "number", number, "guesses", guesses, "guideUses", guideUses))
                .when().post("/api/puzzles/" + mode + "/today/results")
                .then();
    }

    private static ValidatableResponse submit(String player, int guesses, int guideUses) {
        return submit("dong", player, 1, guesses, guideUses);
    }

    private static void rank(ValidatableResponse res, int rank, boolean tied, int solved) {
        res.statusCode(200).body("rank", equalTo(rank)).body("tied", equalTo(tied)).body("solved", equalTo(solved));
    }

    @Test
    void 처음_찾은_사람은_1등이다() {
        rank(submit("player-aaaa", 7, 0), 1, false, 1);
    }

    @Test
    void 시도가_적을수록_앞이고_나중에_더_잘한_사람이_오면_내려간다() {
        rank(submit("player-aaaa", 7, 0), 1, false, 1);
        rank(submit("player-bbbb", 3, 0), 1, false, 2);  // 더 적게 찾음 → 1등
        rank(submit("player-cccc", 5, 0), 2, false, 3);
        rank(submit("player-aaaa", 7, 0), 3, false, 3);  // 다시 열면 지금 순위: 1등 → 3등
    }

    @Test
    void 시도와_가이드_횟수가_같으면_공동이다() {
        rank(submit("player-aaaa", 4, 0), 1, false, 1);
        rank(submit("player-bbbb", 4, 0), 1, true, 2);
        rank(submit("player-aaaa", 4, 0), 1, true, 2);   // 나중에 같은 기록이 오면 먼저 온 사람도 공동
        rank(submit("player-cccc", 6, 0), 3, false, 3);
    }

    @Test
    void 시도가_같으면_방향_가이드를_덜_쓴_쪽이_앞이다() {
        rank(submit("player-aaaa", 4, 2), 1, false, 1);
        rank(submit("player-bbbb", 4, 0), 1, false, 2);
        rank(submit("player-cccc", 4, 1), 2, false, 3);
        rank(submit("player-aaaa", 4, 2), 3, false, 3);
    }

    @Test
    void 같은_브라우저가_다시_보내면_처음_기록으로_답한다() {
        rank(submit("player-aaaa", 5, 0), 1, false, 1);
        rank(submit("player-bbbb", 3, 0), 1, false, 2);
        rank(submit("player-aaaa", 1, 0), 2, false, 2); // 1번이라고 다시 보내도 처음 5번 기록으로 센다
    }

    @Test
    void 모드마다_따로_센다() {
        rank(submit("player-aaaa", 5, 0), 1, false, 1);
        rank(submit("world", "player-aaaa", 1, 9, 0), 1, false, 1);
    }

    @Test
    void 오늘_문제가_아니면_받지_않는다() {
        submit("dong", "player-aaaa", 2, 5, 0).statusCode(400);
    }

    @Test
    void 이상한_값은_받지_않는다() {
        submit("dong", "player-aaaa", 1, 0, 0).statusCode(400);        // 추측 0번
        submit("dong", "player-aaaa", 1, 3, 4).statusCode(400);        // 가이드가 추측보다 많음
        submit("dong", "a b", 1, 3, 0).statusCode(400);                // 기기 번호 모양이 이상함
    }
}
