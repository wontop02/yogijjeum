package com.yogijjeum.puzzle.dto;

import com.yogijjeum.region.Region;

public record RegionResponse(String code, String name, String areaName, String fullName) {

    public static RegionResponse from(Region region) {
        return new RegionResponse(region.code(), region.name(), region.areaName(), region.fullName());
    }
}
