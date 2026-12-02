package com.yogijjeum.puzzle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yogijjeum.region.Regions;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AnswerPickerTest {

    @Test
    void 동네_모드_첫날_정답은_프로토타입과_같은_동이다() {
        Regions dong = Regions.load("regions/dong.csv");

        int index = AnswerPicker.pick(0, dong.size(), AnswerPicker.DONG_STEP, AnswerPicker.DONG_OFFSET);

        assertThat(index).isEqualTo(2011);
        assertThat(dong.get(index).code()).isEqualTo("4159755000");
    }

    @Test
    void 동네_모드는_동_개수만큼의_날_동안_정답이_겹치지_않는다() {
        int count = 3559;
        Set<Integer> picked = new HashSet<>();

        for (int day = 0; day < count; day++) {
            picked.add(AnswerPicker.pick(day, count, AnswerPicker.DONG_STEP, AnswerPicker.DONG_OFFSET));
        }

        assertThat(picked).hasSize(count);
    }

    @Test
    void 세계_모드는_20일마다_모든_나라가_한_번씩_나온다() {
        for (int start = 0; start < 100; start += 20) {
            Set<Integer> countries = new HashSet<>();
            for (int day = start; day < start + 20; day++) {
                countries.add(AnswerPicker.pickWorld(day, 20, i -> 500)[0]);
            }
            assertThat(countries).hasSize(20);
        }
    }

    @Test
    void 세계_모드는_같은_나라가_다시_나올_때_다른_세부_지역을_고른다() {
        int detailCount = 368;
        Set<Integer> details = new HashSet<>();

        for (int round = 0; round < detailCount; round++) {
            int[] pick = AnswerPicker.pickWorld(round * 20L, 20, i -> detailCount);
            details.add(pick[1]);
        }

        assertThat(details).hasSize(detailCount);
    }

    @Test
    void 세계_모드_첫날은_네번째_나라에서_고른다() {
        int[] pick = AnswerPicker.pickWorld(0, 20, i -> 368);

        assertThat(pick).containsExactly(3, 2011 % 368);
    }

    @Test
    void 첫날_이전_날짜도_범위_안의_순번을_돌려준다() {
        assertThat(AnswerPicker.pick(-5, 3559, 1297, 2011)).isBetween(0, 3558);
        assertThat(AnswerPicker.pickWorld(-5, 20, i -> 368)[0]).isBetween(0, 19);
    }

    @Test
    void 나라_수가_바뀌어도_한_바퀴_안에서_모든_나라가_한_번씩_나온다() {
        for (int count : new int[]{20, 21, 180, 183, 182}) {
            Set<Integer> countries = new HashSet<>();
            for (int day = 0; day < count; day++) {
                countries.add(AnswerPicker.pickWorld(day, count, i -> 500)[0]);
            }
            assertThat(countries).as("나라 %d개", count).hasSize(count);
        }
    }

    @Test
    void 서로소가_아니면_서로소가_될_때까지_step을_늘린다() {
        assertThat(AnswerPicker.coprimeStep(7, 20)).isEqualTo(7);
        assertThat(AnswerPicker.coprimeStep(7, 21)).isEqualTo(8);
        assertThat(AnswerPicker.coprimeStep(1297, 2594)).isEqualTo(1299);
    }

    @Test
    void step이_개수와_서로소가_아니면_예외가_난다() {
        assertThatThrownBy(() -> AnswerPicker.requireCoprime(4, 10))
                .isInstanceOf(IllegalStateException.class);
    }
}
