package com.yogijjeum.config;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import io.restassured.RestAssured;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

class CorsAcceptanceTest {

    static ValidatableResponse preflight(String origin) {
        return given()
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "GET")
                .when().options("/api/puzzles/dong/today")
                .then();
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
    class 로컬_기본값 {

        @Value("${local.server.port}")
        int port;

        @BeforeEach
        void setUp() {
            RestAssured.port = port;
        }

        @Test
        void localhost_는_어느_포트든_허락한다() {
            preflight("http://localhost:5173").statusCode(200)
                    .header("Access-Control-Allow-Origin", equalTo("http://localhost:5173"));
            preflight("http://localhost:5174").statusCode(200)
                    .header("Access-Control-Allow-Origin", equalTo("http://localhost:5174"));
            preflight("http://127.0.0.1:8000").statusCode(200);
        }

        @Test
        void 같은_와이파이의_폰이_맥_주소로_열어도_허락한다() {
            preflight("http://192.168.219.108:5181").statusCode(200)
                    .header("Access-Control-Allow-Origin", equalTo("http://192.168.219.108:5181"));
        }

        @Test
        void 다른_사이트는_막는다() {
            preflight("https://example.com").statusCode(403)
                    .header("Access-Control-Allow-Origin", nullValue());
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
            properties = "yogijjeum.cors.allowed-origins=https://yogijjeum.com,https://www.yogijjeum.com")
    class 운영처럼_정확한_도메인 {

        @Value("${local.server.port}")
        int port;

        @BeforeEach
        void setUp() {
            RestAssured.port = port;
        }

        @Test
        void 적어_둔_도메인만_허락한다() {
            preflight("https://yogijjeum.com").statusCode(200)
                    .header("Access-Control-Allow-Origin", equalTo("https://yogijjeum.com"));
            preflight("http://localhost:5173").statusCode(403);
            preflight("https://evil.yogijjeum.com").statusCode(403);
        }
    }

    // backend/fly.toml 의 CORS_ALLOWED_ORIGINS 와 같은 값 (docs/decisions/011)
    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
            properties = "yogijjeum.cors.allowed-origins=https://yogijjeum.com,https://www.yogijjeum.com,"
                    + "https://yogijjeum.pages.dev,https://*.yogijjeum.pages.dev")
    class 운영_PR_미리보기 {

        @Value("${local.server.port}")
        int port;

        @BeforeEach
        void setUp() {
            RestAssured.port = port;
        }

        @Test
        void PR_미리보기_주소를_허락한다() {
            preflight("https://feat-mobile-sheet.yogijjeum.pages.dev").statusCode(200)
                    .header("Access-Control-Allow-Origin", equalTo("https://feat-mobile-sheet.yogijjeum.pages.dev"));
            preflight("https://45de9059.yogijjeum.pages.dev").statusCode(200);
        }

        @Test
        void 비슷하게_생긴_다른_주소는_막는다() {
            preflight("https://evilyogijjeum.pages.dev").statusCode(403);
            preflight("https://yogijjeum.pages.dev.evil.com").statusCode(403);
            preflight("https://other.pages.dev").statusCode(403);
            preflight("http://feat.yogijjeum.pages.dev").statusCode(403);
        }
    }
}
