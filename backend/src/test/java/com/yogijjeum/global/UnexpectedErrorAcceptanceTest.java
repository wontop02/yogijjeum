package com.yogijjeum.global;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UnexpectedErrorAcceptanceTest {

    @TestConfiguration
    static class BrokenEndpoint {
        @Bean
        BrokenController brokenController() {
            return new BrokenController();
        }
    }

    @RestController
    static class BrokenController {
        @GetMapping("/test/broken")
        String broken() {
            throw new IllegalStateException("비밀 내부 정보");
        }
    }

    @Value("${local.server.port}")
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void 처리하지_못한_예외는_500과_짧은_문구만_내려간다() {
        String body = given()
                .when().get("/test/broken")
                .then().statusCode(500)
                .body("$", aMapWithSize(1))
                .body("message", equalTo("잠시 뒤 다시 시도해 주세요."))
                .extract().asString();

        org.assertj.core.api.Assertions.assertThat(body)
                .doesNotContain("IllegalStateException")
                .doesNotContain("비밀 내부 정보")
                .doesNotContain("at com.yogijjeum")
                .doesNotContain("trace")
                .doesNotContain("exception");
    }

    @Test
    void 없는_주소는_스프링_기본_404_그대로다() {
        given()
                .when().get("/no-such-path")
                .then().statusCode(404)
                .body(not(containsString("trace")))
                .body(not(containsString("exception")));
    }

    @Test
    void 지원하지_않는_방식은_스프링_기본_405_그대로다() {
        given()
                .when().delete("/api/puzzles/dong/today")
                .then().statusCode(405)
                .body(not(containsString("trace")))
                .body(not(containsString("exception")));
    }
}
