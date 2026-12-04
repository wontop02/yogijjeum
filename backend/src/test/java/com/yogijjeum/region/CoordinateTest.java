package com.yogijjeum.region;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class CoordinateTest {

    @Test
    void 서울시청에서_부산시청까지_대원거리를_계산한다() {
        Coordinate seoul = new Coordinate(37.5663, 126.9779);
        Coordinate busan = new Coordinate(35.1798, 129.0750);

        assertThat(seoul.distanceKmTo(busan)).isCloseTo(325.049, within(0.01));
    }

    @Test
    void 같은_좌표_사이의_거리는_0이다() {
        Coordinate point = new Coordinate(37.0, 127.0);

        assertThat(point.distanceKmTo(point)).isZero();
    }

    @Test
    void 방위는_북쪽에서_시계_방향_각도이고_반대로_보면_180도_차이다() {
        Coordinate seoul = new Coordinate(37.5663, 126.9779);
        Coordinate busan = new Coordinate(35.1798, 129.0750);

        assertThat(seoul.bearingTo(busan)).isCloseTo(144.7, within(0.1));
        assertThat(busan.bearingTo(seoul)).isCloseTo(324.7, within(0.1));
        assertThat(new Coordinate(0, 0).bearingTo(new Coordinate(10, 0))).isCloseTo(0, within(1e-9));
    }

    @Test
    void 날짜변경선_건너편은_가까운_쪽_방향이다() {
        Coordinate westOfLine = new Coordinate(0, 179);
        Coordinate eastOfLine = new Coordinate(0, -179);

        assertThat(westOfLine.bearingTo(eastOfLine)).isCloseTo(90, within(1e-9));
        assertThat(eastOfLine.bearingTo(westOfLine)).isCloseTo(270, within(1e-9));
    }

    @Test
    void 범위를_벗어난_좌표는_만들_수_없다() {
        assertThatThrownBy(() -> new Coordinate(91, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Coordinate(0, 181)).isInstanceOf(IllegalArgumentException.class);
    }
}
