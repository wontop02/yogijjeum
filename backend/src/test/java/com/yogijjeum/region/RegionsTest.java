package com.yogijjeum.region;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegionsTest {

    private final Regions dong = Regions.load("regions/dong.csv");
    private final Regions countries = Regions.load("regions/world/countries.csv");

    @Test
    void 동네_모드는_전국_행정동_3559개를_불러온다() {
        assertThat(dong.size()).isEqualTo(3559);
    }

    @Test
    void 세계_1단계는_남극을_뺀_나라와_영토_257개를_불러온다() {
        assertThat(countries.size()).isEqualTo(257);
    }

    @Test
    void 속한_곳_이름이_같으면_문자열_하나를_같이_쓴다() {
        Region a = dong.findByCode("1111051500").orElseThrow(); // 서울특별시 종로구 청운효자동
        Region b = dong.findByCode("1111053000").orElseThrow(); // 서울특별시 종로구 사직동
        assertThat(a.areaName()).isEqualTo("서울특별시 종로구").isSameAs(b.areaName());
    }

    @Test
    void 코드_순으로_정렬되어_있다() {
        for (Regions regions : new Regions[]{dong, countries}) {
            for (int i = 1; i < regions.size(); i++) {
                assertThat(regions.get(i - 1).code()).isLessThan(regions.get(i).code());
            }
        }
    }

    @Test
    void 이름에_쉼표가_있는_동도_읽는다() {
        Region region = dong.findByCode("2729053500").orElseThrow();

        assertThat(region.name()).isEqualTo("두류1,2동");
        assertThat(region.areaName()).isEqualTo("대구광역시 달서구");
    }

    @Test
    void 나라는_흔히_부르는_한국어_이름을_쓴다() {
        assertThat(countries.findByCode("KOR").orElseThrow().name()).isEqualTo("대한민국");
        assertThat(countries.findByCode("CHN").orElseThrow().name()).isEqualTo("중국");
        assertThat(countries.findByCode("TWN").orElseThrow().name()).isEqualTo("대만");
    }

    @Test
    void 없는_코드는_빈_값이다() {
        assertThat(dong.findByCode("0000000000")).isEmpty();
        assertThat(countries.findByCode("1111051500")).isEmpty();
    }

    @Test
    void 큰따옴표와_쉼표가_섞인_CSV_줄을_나눈다() {
        assertThat(Regions.parseCsvLine("a,\"b,c\",\"d\"\"e\",f"))
                .containsExactly("a", "b,c", "d\"e", "f");
    }
}
