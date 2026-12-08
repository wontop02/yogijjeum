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
 * 모드별 지역 목록.
 * <ul>
 *   <li>동네: 전국 행정동. 서버가 뜰 때 읽어 메모리에 둔다.</li>
 *   <li>세계 1단계: 나라·영토 (어느 나라든 고를 수 있다). 서버가 뜰 때 읽어 메모리에 둔다.</li>
 *   <li>세계 2단계: 정답이 될 수 있는 나라마다 세부 지역. 코드는 "나라코드:지역코드" 꼴이다.
 *       모두 합치면 13만 줄쯤 되어 메모리를 많이 먹는데(힙 약 55MB), 하루에 쓰는 건 정답 나라 하나뿐이다.
 *       그래서 서버가 뜰 때는 줄 수만 세어 두고, 쓸 때 읽어서 최근 몇 나라만 들고 있는다
 *       (docs/incidents/2026-12-08-backend-oom.md).</li>
 * </ul>
 */
@Component
public class RegionCatalog {

    /** 세부 지역을 들고 있을 나라 수. 오늘·어제 정답 나라와 테스트·여유분 */
    static final int DETAIL_CACHE_SIZE = 4;

    private final Regions dong;
    private final Regions worldCountries;
    private final List<String> worldAnswerCountries;
    /** 정답 나라별 세부 지역 수. 정답을 고를 때 필요해서 이것만 늘 들고 있는다 */
    private final Map<String, Integer> worldDetailSizes = new LinkedHashMap<>();
    private final Map<String, Regions> detailCache = new LinkedHashMap<>(DETAIL_CACHE_SIZE + 1, 1f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Regions> eldest) {
            return size() > DETAIL_CACHE_SIZE;
        }
    };

    public RegionCatalog() {
        this.dong = Regions.load("regions/dong.csv");
        this.worldCountries = Regions.load("regions/world/countries.csv");
        this.worldAnswerCountries = readLines("regions/world/answer-countries.txt");
        for (String iso : worldAnswerCountries) {
            if (worldCountries.findByCode(iso).isEmpty()) {
                throw new IllegalStateException("나라 목록에 없는 정답 나라입니다: " + iso);
            }
            // 한 번은 끝까지 읽어서 파일이 깨졌으면 서버가 뜰 때 바로 알게 한다. 목록은 버리고 수만 남긴다
            worldDetailSizes.put(iso, Regions.load(detailPath(iso)).size());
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

    /** 정답이 될 수 있는 나라의 세부 지역. 그 밖의 나라는 빈 값이다. 처음 쓸 때 읽는다. */
    public Optional<Regions> worldDetail(String countryCode) {
        if (!worldDetailSizes.containsKey(countryCode)) {
            return Optional.empty();
        }
        synchronized (detailCache) {
            return Optional.of(detailCache.computeIfAbsent(countryCode, iso -> Regions.load(detailPath(iso))));
        }
    }

    /** 정답이 될 수 있는 나라의 세부 지역 수. 목록을 읽지 않는다. */
    public int worldDetailSize(String countryCode) {
        Integer size = worldDetailSizes.get(countryCode);
        if (size == null) {
            throw new IllegalArgumentException("세부 지역이 없는 나라입니다: " + countryCode);
        }
        return size;
    }

    /** 지금 들고 있는 세부 지역 나라 수 (테스트용) */
    int cachedDetailCount() {
        synchronized (detailCache) {
            return detailCache.size();
        }
    }

    /** 세부 지역 코드("USA:...")에서 나라 코드를 꺼낸다. */
    public static String countryOf(String detailCode) {
        int colon = detailCode.indexOf(':');
        return colon < 0 ? detailCode : detailCode.substring(0, colon);
    }

    private static String detailPath(String iso) {
        return "regions/world/" + iso + ".csv";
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
