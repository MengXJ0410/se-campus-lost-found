package com.trainticket.controller;

import com.trainticket.common.ApiResponse;
import com.trainticket.entity.Station;
import com.trainticket.service.StationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stations")
@RequiredArgsConstructor
public class StationController {

    private final StationService stationService;

    /**
     * 用户端下拉框使用的启用车站列表（公开接口）。
     */
    @GetMapping
    public ApiResponse<List<Station>> listEnabled() {
        return ApiResponse.success(stationService.listEnabled());
    }
}
