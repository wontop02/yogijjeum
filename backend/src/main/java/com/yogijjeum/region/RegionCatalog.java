package com.yogijjeum.region;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 모드별 지역 목록. 서버가 뜰 때 한 번 읽어 메모리에 둔다.
 * <ul>
 *   <li>동네: 전국 행정동</li>
 *   <li>세계 1단계: 나라·영토 (어느 나라든 고를 수 있다)</li>
 *   <li>세계 2단계: 정답이 될 수 있는 나라마다 세부 지역. 코드는 "나라코드:지역코드" 꼴이다.</li>
 * </ul>
 */
@Component
public class RegionCatalog {

    private final Regions dong;
    private final Regions worldCountries;
    private final List<String> worldAnswerCountries;
    private final Map<String, Regions> worldDetails = new LinkedHashMap<>();

    public RegionCatalog() {
        this.dong = Regions.load("regions/dong.csv");
        this.worldCountries = Regions.load("regions/world/countries.csv");
        this.worldAnswerCountries = readLines("regions/world/answer-countries.txt");
        for (String iso : worldAnswerCountries) {
            if (worldCountries.findByCode(iso).isEmpty()) {
                throw new IllegalStateException("나라 목록에 없는 정답 나라입니다: " + iso);
            }
            worldDetails.put(iso, Regions.load("regions/world/" + iso + ".csv"));
        }
    }

    public Regions dong() {
        return dong;
    }

    public Regions worldCountries() {
        return worldCountries;
    }

    /** 세계 모드에서 정답이 될 수 있는 나라. 순서가 정답 순서에 쓰인다 (scripts/world-countries.mjs 순서). */
    public List<String> worldAnswerCountries() {
        return worldAnswerCountries;
    }

    /** 정답이 될 수 있는 나라의 세부 지역. 그 밖의 나라는 빈 값이다. */
    public Optional<Regions> worldDetail(String countryCode) {
        return Optional.ofNullable(worldDetails.get(countryCode));
    }

    /** 세부 지역 코드("USA:...")에서 나라 코드를 꺼낸다. */
    public static String countryOf(String detailCode) {
        int colon = detailCode.indexOf(':');
        return colon < 0 ? detailCode : detailCode.substring(0, colon);
    }

    private static List<String> readLines(String resourcePath) {
        try {
            String text = new ClassPathResource(resourcePath).getContentAsString(StandardCharsets.UTF_8);
            return text.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("목록을 읽지 못했습니다: " + resourcePath, e);
        }
    }
}
