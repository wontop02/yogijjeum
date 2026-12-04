package com.yogijjeum.region;

/**
 * 정답 후보가 되는 지역 하나. 동네 모드에서는 행정동, 세계 모드에서는 나라별 주·도다.
 *
 * @param code     지역 코드 (동네: 행정동 코드 10자리, 세계: Natural Earth adm1_code)
 * @param name     지역 이름만 (예: 사직동, 캘리포니아주)
 * @param areaName 지역이 속한 곳 (예: 서울특별시 종로구, 미국)
 * @param fullName 전체 이름 (예: 서울특별시 종로구 사직동, 미국 캘리포니아주)
 * @param center   경계의 구면 중심점
 */
public record Region(String code, String name, String areaName, String fullName, Coordinate center) {

    public double distanceKmTo(Region other) {
        return center.distanceKmTo(other.center);
    }

    public Compass compassTo(Region other) {
        return center.compassTo(other.center);
    }
}
