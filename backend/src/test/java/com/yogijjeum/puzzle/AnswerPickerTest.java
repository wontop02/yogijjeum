package com.yogijjeum.puzzle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class AnswerPickerTest {

    private final AnswerPicker picker = new AnswerPicker(new byte[32]); // 테스트 전용 키
    private final List<String> codes = IntStream.range(0, 183).mapToObj(i -> "country-" + i).toList();

    private List<String> order(AnswerPicker source, String scope, long cycle, Map<Integer, String> fixed) {
        return IntStream.range(0, codes.size())
                .mapToObj(i -> source.pick(scope, cycle, i, codes, fixed)).toList();
    }

    @Test
    void 한_순회에서_모든_후보가_한_번씩_나온다() {
        assertThat(order(picker, "world-countries", 0, Map.of()))
                .containsExactlyInAnyOrderElementsOf(codes);
    }

    @Test
    void 같은_키의_다른_서버도_같은_날_같은_정답을_고른다() {
        assertThat(order(picker, "dong", 0, Map.of()))
                .isEqualTo(order(new AnswerPicker(new byte[32]), "dong", 0, Map.of()));
    }

    @Test
    void 키나_모드나_순회가_바뀌면_순서가_달라진다() {
        byte[] otherKey = new byte[32];
        otherKey[0] = 1;
        List<String> base = order(picker, "dong", 0, Map.of());
        assertThat(order(new AnswerPicker(otherKey), "dong", 0, Map.of())).isNotEqualTo(base);
        assertThat(order(picker, "world-countries", 0, Map.of())).isNotEqualTo(base);
        assertThat(order(picker, "dong", 1, Map.of())).isNotEqualTo(base);
    }

    @Test
    void 기존_정답을_고정해도_나머지_후보가_겹치지_않는다() {
        Map<Integer, String> fixed = Map.of(0, "country-9", 3, "country-55", 17, "country-1");
        List<String> result = order(picker, "world-countries", 0, fixed);
        fixed.forEach((position, code) -> assertThat(result.get(position)).isEqualTo(code));
        assertThat(result).containsExactlyInAnyOrderElementsOf(codes);
    }

    @Test
    void 새로_출제한_답을_DB에_고정해도_다음_날_순서가_밀리지_않는다() {
        Map<Integer, String> fixed = new HashMap<>(Map.of(0, "country-9", 3, "country-55"));
        List<String> expected = order(picker, "world-countries", 0, fixed);
        List<String> actual = new ArrayList<>();
        for (int i = 0; i < codes.size(); i++) {
            String answer = picker.pick("world-countries", 0, i, codes, fixed);
            actual.add(answer);
            fixed.put(i, answer);
        }
        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    void 기존_답이_중복되거나_후보에서_사라졌으면_조용히_다시_뽑지_않는다() {
        assertThatThrownBy(() -> picker.pick("dong", 0, 1, codes,
                Map.of(0, "country-1", 2, "country-1"))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> picker.pick("dong", 0, 1, codes,
                Map.of(0, "removed"))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 빈_후보나_범위_밖_위치는_거부한다() {
        assertThatThrownBy(() -> picker.pick("dong", 0, 0, List.of(), Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> picker.pick("dong", 0, -1, codes, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
