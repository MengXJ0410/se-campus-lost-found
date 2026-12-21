package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.LocationRequest;
import com.campuslostfound.dto.LocationView;
import com.campuslostfound.service.LocationService;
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
@RequestMapping("/api/admin/locations")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminLocationController {

    private final LocationService locationService;

    @GetMapping
    public ApiResponse<PageResult<LocationView>> list(@RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Integer status,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(locationService.search(keyword, status, page, size));
    }

    @PostMapping
    public ApiResponse<LocationView> create(@Valid @RequestBody LocationRequest request) {
        return ApiResponse.success("校园地点创建成功", locationService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<LocationView> update(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
        return ApiResponse.success("校园地点已更新", locationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        locationService.delete(id);
        return ApiResponse.success("校园地点已删除", null);
    }
}
