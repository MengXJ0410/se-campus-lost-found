package com.trainticket.controller;

import com.trainticket.common.ApiResponse;
import com.trainticket.common.PageResult;
import com.trainticket.dto.StatusUpdateRequest;
import com.trainticket.dto.TrainRequest;
import com.trainticket.dto.TrainView;
import com.trainticket.enums.TrainType;
import com.trainticket.service.TrainService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/trains")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminTrainController {

    private final TrainService trainService;

    @GetMapping
    public ApiResponse<PageResult<TrainView>> list(@RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) TrainType trainType,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(trainService.search(keyword, trainType, status, page, size));
    }

    @GetMapping("/options")
    public ApiResponse<List<TrainView>> options() {
        return ApiResponse.success(trainService.enabledOptions());
    }

    @PostMapping
    public ApiResponse<TrainView> create(@Valid @RequestBody TrainRequest request) {
        return ApiResponse.success("列车创建成功", trainService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<TrainView> update(@PathVariable Long id, @Valid @RequestBody TrainRequest request) {
        return ApiResponse.success("列车信息已更新", trainService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<TrainView> updateStatus(@PathVariable Long id,
                                               @Valid @RequestBody StatusUpdateRequest request) {
        return ApiResponse.success("列车状态已更新", trainService.updateStatus(id, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        trainService.delete(id);
        return ApiResponse.success("列车已删除", null);
    }
}
