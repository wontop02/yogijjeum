package com.yogijjeum.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.sentry.Hint;
import io.sentry.SentryEvent;
import io.sentry.protocol.Request;
import io.sentry.protocol.User;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SentryConfigTest {

    @Test
    void 보내기_전에_헤더_쿠키_본문_IP를_지운다() {
        SentryEvent event = new SentryEvent();
        Request request = new Request();
        request.setUrl("https://api.yogijjeum.com/api/puzzles/dong/today");
        request.setMethod("GET");
        request.setHeaders(Map.of("Fly-Client-IP", "1.2.3.4"));
        request.setCookies("a=b");
        request.setData("{\"regionCode\":\"1\"}");
        request.setEnvs(Map.of("REMOTE_ADDR", "1.2.3.4"));
        event.setRequest(request);
        User user = new User();
        user.setIpAddress("1.2.3.4");
        event.setUser(user);

        SentryEvent sent = new SentryConfig().stripPersonalData().execute(event, new Hint());

        assertThat(sent.getRequest().getHeaders()).isNull();
        assertThat(sent.getRequest().getCookies()).isNull();
        assertThat(sent.getRequest().getData()).isNull();
        assertThat(sent.getRequest().getEnvs()).isNull();
        assertThat(sent.getUser().getIpAddress()).isNull();
        assertThat(sent.getRequest().getUrl()).isEqualTo("https://api.yogijjeum.com/api/puzzles/dong/today");
    }
}
