package com.yogijjeum.puzzle;

import static org.assertj.core.api.Assertions.assertThat;

import com.yogijjeum.region.RegionRegistry;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AnswerPickerTest {

    @Test
    void 첫날_정답은_프로토타입과_같은_동이다() {
        RegionRegistry registry = new RegionRegistry();

        int index = AnswerPicker.pick(0, registry.size());

        assertThat(index).isEqualTo(2011);
        assertThat(registry.get(index).code()).isEqualTo("4159755000");
    }

    @Test
    void 전체_개수만큼의_날_동안_정답이_겹치지_않는다() {
        int count = 3559;
        Set<Integer> picked = new HashSet<>();

        for (int day = 0; day < count; day++) {
            picked.add(AnswerPicker.pick(day, count));
        }

        assertThat(picked).hasSize(count);
    }

    @Test
    void 첫날_이전_날짜도_범위_안의_순번을_돌려준다() {
        assertThat(AnswerPicker.pick(-5, 3559)).isBetween(0, 3558);
    }
}
