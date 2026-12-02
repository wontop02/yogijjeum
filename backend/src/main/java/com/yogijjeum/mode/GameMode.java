package com.yogijjeum.mode;

import com.yogijjeum.global.BadRequestException;
import java.time.LocalDate;
import java.util.Arrays;

/**
 * 게임 모드. 모드마다 매일의 정답이 따로 있다.
 * <ul>
 *   <li>동네: 전국 행정동 가운데 하나를 찾는다.</li>
 *   <li>세계: 먼저 나라를 찾고(1단계), 그 나라 안의 세부 지역을 찾는다(2단계).</li>
 * </ul>
 */
public enum GameMode {

    DONG("dong", LocalDate.of(2026, 12, 2)),
    WORLD("world", LocalDate.of(2026, 12, 2));

    private final String path;
    private final LocalDate firstDay;

    GameMode(String path, LocalDate firstDay) {
        this.path = path;
        this.firstDay = firstDay;
    }

    /** URL 에 쓰는 이름(dong, world)으로 모드를 찾는다. */
    public static GameMode fromPath(String path) {
        return Arrays.stream(values())
                .filter(mode -> mode.path.equals(path))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("없는 게임 모드입니다: " + path));
    }

    public String path() {
        return path;
    }

    public LocalDate firstDay() {
        return firstDay;
    }
}
