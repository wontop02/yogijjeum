package com.yogijjeum.region;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;

/**
 * 한 모드의 전체 지역 목록. 코드 순으로 정렬되어 있고, 정답 순서는 이 순서에 의존한다.
 */
public class Regions {

    private final List<Region> regions;
    private final Map<String, Region> byCode;

    public Regions(List<Region> regions) {
        this.regions = regions.stream().sorted(Comparator.comparing(Region::code)).toList();
        this.byCode = this.regions.stream()
                .collect(Collectors.toUnmodifiableMap(Region::code, Function.identity()));
    }

    /** 클래스패스의 CSV(code,name,area_name,full_name,lat,lng)를 읽는다. */
    public static Regions load(String resourcePath) {
        try (InputStream in = new ClassPathResource(resourcePath).getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            List<Region> result = new ArrayList<>();
            // 속한 곳 이름("서울특별시 종로구", "Chiba" 등)은 수십~수천 줄이 같아서 하나만 두고 같이 쓴다
            Map<String, String> sharedAreaNames = new HashMap<>();
            reader.readLine(); // 헤더
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    result.add(toRegion(parseCsvLine(line), sharedAreaNames));
                }
            }
            return new Regions(result);
        } catch (IOException e) {
            throw new UncheckedIOException("지역 데이터를 읽지 못했습니다: " + resourcePath, e);
        }
    }

    public int size() {
        return regions.size();
    }

    public Region get(int index) {
        return regions.get(index);
    }

    public List<String> codes() {
        return regions.stream().map(Region::code).toList();
    }

    public Optional<Region> findByCode(String code) {
        return Optional.ofNullable(byCode.get(code));
    }

    private static Region toRegion(List<String> f, Map<String, String> sharedAreaNames) {
        if (f.size() != 6) {
            throw new IllegalStateException("지역 데이터 열 개수가 맞지 않습니다: " + f);
        }
        String areaName = sharedAreaNames.computeIfAbsent(f.get(2), name -> name);
        return new Region(f.get(0), f.get(1), areaName, f.get(3),
                new Coordinate(Double.parseDouble(f.get(4)), Double.parseDouble(f.get(5))));
    }

    /** 큰따옴표로 감싼 칸(예: "두류1,2동")을 처리하는 간단한 CSV 한 줄 파서. */
    static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                fields.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        fields.add(cur.toString());
        return fields;
    }
}
