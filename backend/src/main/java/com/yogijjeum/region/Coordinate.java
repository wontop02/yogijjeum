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

    /**
     * 이 좌표에서 본 상대 좌표의 방위(북쪽에서 시계 방향, 0 이상 360 미만 도). 프론트 지도가 메르카토르라서,
     * 지도 위 두 점을 이은 직선 방향과 같은 항정선(rhumb line) 방위를 쓴다.
     * 경도 차이는 날짜변경선을 넘는 짧은 쪽으로 잰다(세계 지도가 옆으로 이어져 있다).
     */
    public double bearingTo(Coordinate other) {
        double dLng = Math.toRadians(other.lng - lng);
        dLng = Math.atan2(Math.sin(dLng), Math.cos(dLng));
        double dPsi = mercatorY(other.lat) - mercatorY(lat);
        double degrees = Math.toDegrees(Math.atan2(dLng, dPsi));
        return degrees < 0 ? degrees + 360 : degrees;
    }

    private static double mercatorY(double latDegrees) {
        double lat = Math.toRadians(Math.max(-89.9, Math.min(89.9, latDegrees))); // 극점에서 무한대가 되지 않게
        return Math.log(Math.tan(Math.PI / 4 + lat / 2));
    }
}
