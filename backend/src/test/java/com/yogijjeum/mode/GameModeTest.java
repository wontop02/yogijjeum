package com.yogijjeum.mode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yogijjeum.global.BadRequestException;
import org.junit.jupiter.api.Test;

class GameModeTest {

    @Test
    void URL_이름으로_모드를_찾는다() {
        assertThat(GameMode.fromPath("dong")).isEqualTo(GameMode.DONG);
        assertThat(GameMode.fromPath("world")).isEqualTo(GameMode.WORLD);
    }

    @Test
    void 없는_모드_이름이면_예외가_난다() {
        assertThatThrownBy(() -> GameMode.fromPath("moon"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("없는 게임 모드입니다: moon");
    }
}
