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
import org.springframework.beans.factory.annotation.Autowired;
import com.yogijjeum.mode.GameMode;
import java.time.LocalDate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties =
        "spring.datasource.url=jdbc:h2:mem:puzzle-acceptance;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
class PuzzleAcceptanceTest {

    // 2026-12-03 한국 시간 낮 = 두 모드 모두 1번 문제
    private static final String DONG_ANSWER = "1219032000";                    // 전남광주통합특별시 광양시 옥룡면
    private static final String WORLD_ANSWER = "MEX:50627088B28469606214618";  // 멕시코 Hidalgo Huichapan
    private static final String WORLD_OTHER_IN_MEX = "MEX:50627088B28473489349448"; // 멕시코 Hidalgo Atlapexco

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-03T03:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    DailyPuzzleRepository puzzleRepository;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        // 선택 방식이 바뀌어도 이미 출제한 문제의 거리·방향·응답은 같아야 한다.
        LocalDate date = LocalDate.of(2026, 12, 3);
        puzzleRepository.findByModeAndPuzzleDate(GameMode.DONG, date)
                .orElseGet(() -> puzzleRepository.saveAndFlush(new DailyPuzzle(GameMode.DONG, date, 1, DONG_ANSWER)));
        puzzleRepository.findByModeAndPuzzleDate(GameMode.WORLD, date)
                .orElseGet(() -> puzzleRepository.saveAndFlush(new DailyPuzzle(GameMode.WORLD, date, 1, WORLD_ANSWER)));
    }

    private static io.restassured.response.ValidatableResponse guess(String mode, String code) {
        return post(mode, Map.of("regionCode", code));
    }

    private static io.restassured.response.ValidatableResponse guessWithGuide(String mode, String code) {
        return post(mode, Map.of("regionCode", code, "guide", true));
    }

    private static io.restassured.response.ValidatableResponse post(String mode, Map<String, Object> body) {
        return given().contentType(ContentType.JSON).body(body)
                .when().post("/api/puzzles/" + mode + "/today/guesses")
                .then();
    }

    // ---------- 동네 ----------

    @Test
    void 오늘_문제_정보에는_정답이_없다() {
        given()
                .when().get("/api/puzzles/dong/today")
                .then().statusCode(200)
                .body("mode", equalTo("dong"))
                .body("number", equalTo(1))
                .body("date", equalTo("2026-12-03"))
                .body("regionCount", equalTo(3559))
                .body("answer", nullValue());
    }

    @Test
    void 틀린_동을_고르면_거리만_알려준다() {
        guess("dong", "1111051500").statusCode(200) // 서울 종로구 청운효자동
                .body("correct", equalTo(false))
                .body("distanceKm", equalTo(287.146f))
                .body("countryCorrect", nullValue())
                .body("answer", nullValue())
                .body("bearing", nullValue());
    }

    @Test
    void 방향_가이드를_켜고_틀린_동을_고르면_정답_쪽_방위도_알려준다() {
        guessWithGuide("dong", "1111051500").statusCode(200) // 서울 종로구 → 전남 광양 옥룡면, 168도라 남쪽
                .body("distanceKm", equalTo(287.146f))
                .body("bearing", equalTo(180));
    }

    @Test
    void 방향_가이드를_켜도_정답을_고르면_방향은_없다() {
        guessWithGuide("dong", DONG_ANSWER).statusCode(200)
                .body("correct", equalTo(true))
                .body("bearing", nullValue());
    }

    @Test
    void 정답을_고르면_정답_동을_알려준다() {
        guess("dong", DONG_ANSWER).statusCode(200)
                .body("correct", equalTo(true))
                .body("answer.code", equalTo(DONG_ANSWER));
    }

    @Test
    void 포기하면_정답을_알려준다() {
        given()
                .when().post("/api/puzzles/dong/today/give-up")
                .then().statusCode(200)
                .body("code", equalTo(DONG_ANSWER));
    }

    @Test
    void 없는_동_코드는_400이다() {
        guess("dong", "0000000000").statusCode(400)
                .body("message", equalTo("없는 지역 코드입니다: 0000000000"));
    }

    @Test
    void 동_코드가_비어_있으면_400이다() {
        guess("dong", "").statusCode(400)
                .body("message", equalTo("지역 코드를 보내 주세요."));
    }

    // ---------- 세계 ----------

    @Test
    void 세계_모드_문제_정보는_고를_수_있는_나라_수를_준다() {
        given()
                .when().get("/api/puzzles/world/today")
                .then().statusCode(200)
                .body("mode", equalTo("world"))
                .body("number", equalTo(1))
                .body("regionCount", equalTo(257));
    }

    @Test
    void 틀린_나라를_고르면_정답_나라까지_중심점_거리를_알려준다() {
        guess("world", "JPN").statusCode(200)
                .body("correct", equalTo(false))
                .body("countryCorrect", equalTo(false))
                .body("distanceKm", equalTo(10761.876f));
    }

    @Test
    void 방향_가이드를_켜고_틀린_나라를_고르면_정답_나라_쪽_방향을_알려준다() {
        guessWithGuide("world", "JPN").statusCode(200) // 일본 → 멕시코, 태평양 건너 동쪽
                .body("countryCorrect", equalTo(false))
                .body("bearing", equalTo(90));
    }

    @Test
    void 방향_가이드를_켜고_정답_나라를_고르면_방향은_없다() {
        guessWithGuide("world", "MEX").statusCode(200)
                .body("countryCorrect", equalTo(true))
                .body("bearing", nullValue());
    }

    @Test
    void 방향_가이드를_켜고_정답_나라_안의_틀린_지역을_고르면_방향을_알려준다() {
        guessWithGuide("world", WORLD_OTHER_IN_MEX).statusCode(200) // Atlapexco → Huichapan, 남서쪽
                .body("bearing", equalTo(225));
    }

    @Test
    void 정답_나라를_고르면_2단계로_넘어간다() {
        guess("world", "MEX").statusCode(200)
                .body("correct", equalTo(false))
                .body("countryCorrect", equalTo(true))
                .body("distanceKm", equalTo(0.0f));
    }

    @Test
    void 정답_나라_안의_틀린_지역을_고르면_거리를_알려준다() {
        guess("world", WORLD_OTHER_IN_MEX).statusCode(200)
                .body("correct", equalTo(false))
                .body("countryCorrect", nullValue())
                .body("distanceKm", equalTo(154.595f));
    }

    @Test
    void 정답_지역을_고르면_정답을_알려준다() {
        guess("world", WORLD_ANSWER).statusCode(200)
                .body("correct", equalTo(true))
                .body("answer.fullName", equalTo("Huichapan, Hidalgo, 멕시코"));
    }

    @Test
    void 정답_나라가_아닌_곳의_세부_지역은_400이다() {
        guess("world", "KOR:1111051500").statusCode(400)
                .body("message", equalTo("정답 나라 안의 지역만 고를 수 있습니다: KOR:1111051500"));
    }

    @Test
    void 세계_모드_포기하면_정답_지역을_알려준다() {
        given()
                .when().post("/api/puzzles/world/today/give-up")
                .then().statusCode(200)
                .body("code", equalTo(WORLD_ANSWER));
    }

    @Test
    void 동네_모드에_나라_코드를_보내면_400이다() {
        guess("dong", "KOR").statusCode(400);
    }

    @Test
    void 없는_모드는_400이다() {
        given()
                .when().get("/api/puzzles/moon/today")
                .then().statusCode(400)
                .body("message", equalTo("없는 게임 모드입니다: moon"));
    }
}
