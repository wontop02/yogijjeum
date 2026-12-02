package com.yogijjeum.puzzle.dto;

import com.yogijjeum.region.Region;

public record RegionResponse(String code, String fullName, String sidoName, String sggName, String name) {

    public static RegionResponse from(Region region) {
        return new RegionResponse(region.code(), region.fullName(), region.sidoName(), region.sggName(), region.name());
    }
}
