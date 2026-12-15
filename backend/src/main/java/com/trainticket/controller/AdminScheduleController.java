package com.trainticket.controller;

import com.trainticket.common.ApiResponse;
import com.trainticket.common.PageResult;
import com.trainticket.dto.InventoryUpdateRequest;
import com.trainticket.dto.InventoryView;
import com.trainticket.dto.ScheduleCreateRequest;
import com.trainticket.dto.ScheduleStatusRequest;
import com.trainticket.dto.ScheduleView;
import com.trainticket.enums.ScheduleStatus;
import com.trainticket.service.ScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/schedules")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    public ApiResponse<PageResult<ScheduleView>> list(
            @RequestParam(required = false) String trainNo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) ScheduleStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(scheduleService.searchAdmin(trainNo, date, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<ScheduleView> detail(@PathVariable Long id) {
        return ApiResponse.success(scheduleService.getAdminDetail(id));
    }

    @PostMapping
    public ApiResponse<ScheduleView> create(@Valid @RequestBody ScheduleCreateRequest request) {
        return ApiResponse.success("发车计划创建成功", scheduleService.create(request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<ScheduleView> updateStatus(@PathVariable Long id,
                                                  @Valid @RequestBody ScheduleStatusRequest request) {
        return ApiResponse.success("发车计划状态已更新", scheduleService.updateStatus(id, request.getStatus()));
    }

    @PutMapping("/{scheduleId}/inventories/{inventoryId}")
    public ApiResponse<InventoryView> updateInventory(@PathVariable Long scheduleId,
                                                      @PathVariable Long inventoryId,
                                                      @Valid @RequestBody InventoryUpdateRequest request) {
        return ApiResponse.success("票价与库存已更新",
                scheduleService.updateInventory(scheduleId, inventoryId, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        scheduleService.delete(id);
        return ApiResponse.success("发车计划已删除", null);
    }
}
