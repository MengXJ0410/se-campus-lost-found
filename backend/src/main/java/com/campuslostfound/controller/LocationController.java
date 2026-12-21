package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.dto.HotLocationView;
import com.campuslostfound.dto.LocationView;
import com.campuslostfound.service.LocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    @GetMapping
    public ApiResponse<List<LocationView>> listEnabled() {
        return ApiResponse.success(locationService.listEnabled());
    }

    @GetMapping("/hot")
    public ApiResponse<List<HotLocationView>> hotLocations() {
        return ApiResponse.success(locationService.hotLocations(6));
    }
}
