package com.trainticket.controller;

import com.trainticket.common.ApiResponse;
import com.trainticket.common.PageResult;
import com.trainticket.dto.StationRequest;
import com.trainticket.entity.Station;
import com.trainticket.service.StationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/stations")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminStationController {

    private final StationService stationService;

    @GetMapping
    public ApiResponse<PageResult<Station>> list(@RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Integer status,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(stationService.search(keyword, status, page, size));
    }

    @PostMapping
    public ApiResponse<Station> create(@Valid @RequestBody StationRequest request) {
        return ApiResponse.success("车站创建成功", stationService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Station> update(@PathVariable Long id, @Valid @RequestBody StationRequest request) {
        return ApiResponse.success("车站信息已更新", stationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        stationService.delete(id);
        return ApiResponse.success("车站已删除", null);
    }
}
