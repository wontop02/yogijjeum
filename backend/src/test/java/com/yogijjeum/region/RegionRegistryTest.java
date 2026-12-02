package com.yogijjeum.region;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegionRegistryTest {

    private final RegionRegistry registry = new RegionRegistry();

    @Test
    void 전국_행정동_3559개를_불러온다() {
        assertThat(registry.size()).isEqualTo(3559);
    }

    @Test
    void 코드_순으로_정렬되어_있다() {
        for (int i = 1; i < registry.size(); i++) {
            assertThat(registry.get(i - 1).code()).isLessThan(registry.get(i).code());
        }
    }

    @Test
    void 이름에_쉼표가_있는_동도_읽는다() {
        Region region = registry.findByCode("2729053500").orElseThrow();

        assertThat(region.name()).isEqualTo("두류1,2동");
        assertThat(region.sggName()).isEqualTo("달서구");
    }

    @Test
    void 없는_코드는_빈_값이다() {
        assertThat(registry.findByCode("0000000000")).isEmpty();
    }

    @Test
    void 큰따옴표와_쉼표가_섞인_CSV_줄을_나눈다() {
        assertThat(RegionRegistry.parseCsvLine("a,\"b,c\",\"d\"\"e\",f"))
                .containsExactly("a", "b,c", "d\"e", "f");
    }
}
