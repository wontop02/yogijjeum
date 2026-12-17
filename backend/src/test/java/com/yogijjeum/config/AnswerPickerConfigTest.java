package com.yogijjeum.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yogijjeum.puzzle.AnswerPicker;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

class AnswerPickerConfigTest {

    @Test
    void 운영은_키가_없으면_로컬_난수로_대체하지_않고_기동에_실패한다() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("prod");
            context.register(AnswerPickerConfig.class);
            assertThatThrownBy(context::refresh).hasRootCauseMessage(
                    "PUZZLE_ANSWER_KEY에 32바이트 이상 난수의 Base64 값을 설정해 주세요.");
        }
    }

    @Test
    void 운영은_명시한_키로만_기동한다() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("prod");
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test-key",
                    Map.of("yogijjeum.answers.key", Base64.getEncoder().encodeToString(new byte[32]))));
            context.register(AnswerPickerConfig.class);
            context.refresh();
            assertThat(context.getBeansOfType(AnswerPicker.class)).hasSize(1).containsKey("productionAnswerPicker");
        }
    }

    @Test
    void 잘못된_키_값은_예외에_노출하지_않는다() {
        String invalid = "deliberately-invalid-test-input";
        assertThatThrownBy(() -> new AnswerPickerConfig().productionAnswerPicker(invalid))
                .isInstanceOf(IllegalStateException.class).hasNoCause().hasMessageNotContaining(invalid);
    }
}
