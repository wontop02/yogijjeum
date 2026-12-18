package com.yogijjeum.config;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;

import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// 운영(prod) 설정으로 띄워서, Fly 가 30초마다 부르는 /actuator/health 가 DB 를 건드리지 않는지 본다.
// DB 를 검사하면 Neon 이 잠들지 못해 무료 사용량을 다 쓴다 (docs/incidents/2026-12-18-neon-compute-exhausted.md)
@ActiveProfiles("prod")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "DB_URL=jdbc:h2:mem:health;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
        "DB_USERNAME=sa",
        "DB_PASSWORD=",
        "CORS_ALLOWED_ORIGINS=https://yogijjeum.com",
        // 테스트용 가짜 키 (32바이트 0)
        "PUZZLE_ANSWER_KEY=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "management.server.port=0"
})
class HealthCheckAcceptanceTest {

    @Value("${local.server.port}")
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void 공개_상태_확인은_DB_를_검사하지_않는다() {
        given().when().get("/actuator/health")
                .then().statusCode(200)
                .body("status", equalTo("UP"))
                .body("components", aMapWithSize(1))
                .body("components", hasKey("ping"));
    }
}
