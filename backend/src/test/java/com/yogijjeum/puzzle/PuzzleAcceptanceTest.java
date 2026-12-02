package com.yogijjeum.puzzle;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PuzzleAcceptanceTest {

    // 2026-12-02 한국 시간 낮 = 1번 문제. 정답은 4159755000
    private static final String ANSWER = "4159755000";

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-02T03:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Value("${local.server.port}")
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void 오늘_문제_정보에는_정답이_없다() {
        given()
                .when().get("/api/puzzles/today")
                .then().statusCode(200)
                .body("number", equalTo(1))
                .body("date", equalTo("2026-12-02"))
                .body("regionCount", equalTo(3559))
                .body("answer", nullValue());
    }

    @Test
    void 틀린_동을_고르면_거리만_알려준다() {
        // 서울 종로구 청운효자동
        given().contentType(ContentType.JSON).body(Map.of("regionCode", "1111051500"))
                .when().post("/api/puzzles/today/guesses")
                .then().statusCode(200)
                .body("regionCode", equalTo("1111051500"))
                .body("correct", equalTo(false))
                .body("distanceKm", equalTo(43.865f))
                .body("answer", nullValue());
    }

    @Test
    void 정답을_고르면_정답_동을_알려준다() {
        given().contentType(ContentType.JSON).body(Map.of("regionCode", ANSWER))
                .when().post("/api/puzzles/today/guesses")
                .then().statusCode(200)
                .body("correct", equalTo(true))
                .body("distanceKm", equalTo(0.0f))
                .body("answer.code", equalTo(ANSWER));
    }

    @Test
    void 포기하면_정답을_알려준다() {
        given()
                .when().post("/api/puzzles/today/give-up")
                .then().statusCode(200)
                .body("code", equalTo(ANSWER));
    }

    @Test
    void 없는_동_코드는_400이다() {
        given().contentType(ContentType.JSON).body(Map.of("regionCode", "0000000000"))
                .when().post("/api/puzzles/today/guesses")
                .then().statusCode(400)
                .body("message", equalTo("없는 행정동 코드입니다: 0000000000"));
    }

    @Test
    void 동_코드가_비어_있으면_400이다() {
        given().contentType(ContentType.JSON).body(Map.of("regionCode", ""))
                .when().post("/api/puzzles/today/guesses")
                .then().statusCode(400)
                .body("message", equalTo("행정동 코드를 보내 주세요."));
    }
}
