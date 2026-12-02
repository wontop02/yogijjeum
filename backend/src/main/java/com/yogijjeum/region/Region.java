package com.yogijjeum.region;

/**
 * 행정동 하나.
 *
 * @param code     행정동 코드 (10자리, adm_cd2)
 * @param fullName 시·도부터 붙인 전체 이름 (예: 서울특별시 종로구 사직동)
 * @param name     동 이름만 (예: 사직동)
 * @param center   경계의 구면 중심점
 */
public record Region(
        String code,
        String fullName,
        String sidoName,
        String sggName,
        String name,
        Coordinate center
) {

    public double distanceKmTo(Region other) {
        return center.distanceKmTo(other.center);
    }
}
