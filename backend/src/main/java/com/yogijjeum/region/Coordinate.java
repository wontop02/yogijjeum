package com.yogijjeum.region;

/**
 * 위도·경도 좌표. 거리는 지구를 반지름 6371km 구로 보고 대원 거리(하버사인)로 계산한다.
 * 프론트의 d3.geoDistance 와 같은 방식이라 화면과 서버의 거리가 같다.
 */
public record Coordinate(double lat, double lng) {

    private static final double EARTH_RADIUS_KM = 6371.0;

    public Coordinate {
        if (lat < -90 || lat > 90 || lng < -180 || lng > 180) {
            throw new IllegalArgumentException("좌표 범위를 벗어났습니다: " + lat + ", " + lng);
        }
    }

    public double distanceKmTo(Coordinate other) {
        double lat1 = Math.toRadians(lat);
        double lat2 = Math.toRadians(other.lat);
        double dLat = lat2 - lat1;
        double dLng = Math.toRadians(other.lng - lng);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(h)));
    }
}
