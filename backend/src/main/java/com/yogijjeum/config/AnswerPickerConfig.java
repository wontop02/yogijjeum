package com.yogijjeum.config;

import com.yogijjeum.puzzle.AnswerPicker;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class AnswerPickerConfig {

    @Bean
    @Profile("prod")
    public AnswerPicker productionAnswerPicker(@Value("${yogijjeum.answers.key:}") String encodedKey) {
        try {
            return new AnswerPicker(Base64.getDecoder().decode(encodedKey));
        } catch (IllegalArgumentException e) {
            // 실제 키나 잘못된 입력을 예외 메시지·원인에 남기지 않는다.
            throw new IllegalStateException("PUZZLE_ANSWER_KEY에 32바이트 이상 난수의 Base64 값을 설정해 주세요.");
        }
    }

    @Bean
    @Profile("!prod")
    public AnswerPicker localAnswerPicker() {
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        return new AnswerPicker(secret);
    }
}
