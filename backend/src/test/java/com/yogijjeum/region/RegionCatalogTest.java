package com.yogijjeum.region;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegionCatalogTest {

    private static final RegionCatalog catalog = new RegionCatalog();

    @Test
    void 정답_나라는_처음_20개_나라부터_시작한다() {
        assertThat(catalog.worldAnswerCountries()).startsWith(
                "KOR", "JPN", "CHN", "TWN", "VNM", "THA", "IDN", "IND", "AUS", "USA",
                "CAN", "MEX", "BRA", "GBR", "FRA", "DEU", "ITA", "ESP", "RUS", "TUR");
        assertThat(catalog.worldAnswerCountries()).hasSizeGreaterThan(150).doesNotHaveDuplicates();
    }

    @Test
    void 정답_나라의_세부_지역을_모두_불러온다() {
        for (String iso : catalog.worldAnswerCountries()) {
            Regions detail = catalog.worldDetail(iso).orElseThrow();
            assertThat(detail.size()).as(iso).isGreaterThanOrEqualTo(15);
            assertThat(detail.get(0).code()).as(iso).startsWith(iso + ":");
        }
    }

    @Test
    void 세부_지역_수는_목록을_읽지_않고_알려_주고_실제_목록_수와_같다() {
        for (String iso : catalog.worldAnswerCountries()) {
            assertThat(catalog.worldDetailSize(iso)).as(iso).isEqualTo(catalog.worldDetail(iso).orElseThrow().size());
        }
    }

    @Test
    void 세부_지역은_최근_몇_나라만_들고_있는다() {
        RegionCatalog fresh = new RegionCatalog();
        assertThat(fresh.cachedDetailCount()).isZero(); // 뜰 때는 세부 지역을 들고 있지 않는다

        for (String iso : fresh.worldAnswerCountries()) {
            fresh.worldDetail(iso);
        }
        assertThat(fresh.cachedDetailCount()).isEqualTo(RegionCatalog.DETAIL_CACHE_SIZE);
    }

    @Test
    void 같은_나라를_다시_물으면_다시_읽지_않는다() {
        assertThat(catalog.worldDetail("JPN").orElseThrow()).isSameAs(catalog.worldDetail("JPN").orElseThrow());
    }

    @Test
    void 한국_세부_지역은_행정동이다() {
        Region dong = catalog.worldDetail("KOR").orElseThrow().findByCode("KOR:1111051500").orElseThrow();

        assertThat(dong.name()).isEqualTo("청운효자동");
        assertThat(dong.fullName()).isEqualTo("대한민국 서울특별시 종로구 청운효자동");
    }

    @Test
    void 다른_나라_세부_지역은_이름_상위지역_나라_순서로_쓴다() {
        Regions usa = catalog.worldDetail("USA").orElseThrow();

        assertThat(usa.size()).isEqualTo(3233);
        assertThat(usa.get(0).fullName()).endsWith(", 미국");
    }

    @Test
    void 세부_지역_이름에_깨진_글자가_없다() {
        for (String iso : catalog.worldAnswerCountries()) {
            Regions detail = catalog.worldDetail(iso).orElseThrow();
            for (int i = 0; i < detail.size(); i++) {
                Region region = detail.get(i);
                assertThat(region.name() + " " + region.areaName()).as(region.code())
                        .doesNotContain("?", "\uFFFD")
                        .doesNotContainPattern("[\u00C2-\u00F4][\u0080-\u00BF]"); // "TorsÃ¥ker" 같은 인코딩 꼬임
            }
        }
    }

    @Test
    void 정답_나라가_아니면_세부_지역이_없다() {
        assertThat(catalog.worldDetail("VAT")).isEmpty(); // 바티칸
    }

    @Test
    void 세부_지역_코드에서_나라_코드를_꺼낸다() {
        assertThat(RegionCatalog.countryOf("USA:52423323B10055621117527")).isEqualTo("USA");
        assertThat(RegionCatalog.countryOf("JPN")).isEqualTo("JPN");
    }
}
