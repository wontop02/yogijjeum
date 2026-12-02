package com.yogijjeum.region;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 전체 행정동 목록. 서버가 뜰 때 regions.csv 를 한 번 읽어 메모리에 둔다.
 * 목록은 행정동 코드 순으로 정렬되어 있고, 정답 순서는 이 순서에 의존한다.
 */
@Component
public class RegionRegistry {

    private static final String DATA_FILE = "regions.csv";

    private final List<Region> regions;
    private final Map<String, Region> byCode;

    public RegionRegistry() {
        this(load(new ClassPathResource(DATA_FILE)));
    }

    RegionRegistry(List<Region> regions) {
        this.regions = regions.stream().sorted(Comparator.comparing(Region::code)).toList();
        this.byCode = this.regions.stream().collect(Collectors.toUnmodifiableMap(Region::code, Function.identity()));
    }

    public int size() {
        return regions.size();
    }

    public Region get(int index) {
        return regions.get(index);
    }

    public Optional<Region> findByCode(String code) {
        return Optional.ofNullable(byCode.get(code));
    }

    private static List<Region> load(ClassPathResource resource) {
        try (InputStream in = resource.getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            List<Region> result = new ArrayList<>();
            reader.readLine(); // 헤더
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    result.add(toRegion(parseCsvLine(line)));
                }
            }
            return result;
        } catch (IOException e) {
            throw new UncheckedIOException("행정동 데이터를 읽지 못했습니다: " + DATA_FILE, e);
        }
    }

    private static Region toRegion(List<String> f) {
        if (f.size() != 7) {
            throw new IllegalStateException("행정동 데이터 열 개수가 맞지 않습니다: " + f);
        }
        return new Region(f.get(0), f.get(1), f.get(2), f.get(3), f.get(4),
                new Coordinate(Double.parseDouble(f.get(5)), Double.parseDouble(f.get(6))));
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
