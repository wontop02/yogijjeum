package com.yogijjeum.config;

import io.sentry.SentryOptions;
import io.sentry.protocol.Request;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Sentry 로 보내기 직전에 개인정보가 될 수 있는 값을 지운다.
 * send-default-pii: false 로도 대부분 빠지지만, Fly 가 붙이는 Fly-Client-IP 같은 헤더는
 * 남을 수 있어서 헤더·쿠키·본문·IP 를 통째로 비운다. (주소와 요청 방식만 남는다)
 * DSN 이 없어 Sentry 가 꺼져 있으면 이 빈은 쓰이지 않는다.
 */
@Configuration
public class SentryConfig {

    @Bean
    SentryOptions.BeforeSendCallback stripPersonalData() {
        return (event, hint) -> {
            Request request = event.getRequest();
            if (request != null) {
                request.setHeaders(null);
                request.setCookies(null);
                request.setData(null);
                request.setEnvs(null);
            }
            if (event.getUser() != null) {
                event.getUser().setIpAddress(null);
            }
            return event;
        };
    }
}
