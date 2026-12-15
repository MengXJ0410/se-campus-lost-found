package com.trainticket.controller;

import com.trainticket.common.ApiResponse;
import com.trainticket.common.PageResult;
import com.trainticket.dto.ScheduleView;
import com.trainticket.dto.TicketSearchQuery;
import com.trainticket.service.ScheduleService;
import com.trainticket.service.TicketQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketQueryService ticketQueryService;
    private final ScheduleService scheduleService;

    /**
     * 车票综合查询：出发站、到达站、日期、列车类型、价格区间、排序与分页。
     */
    @GetMapping("/search")
    public ApiResponse<PageResult<ScheduleView>> search(@Valid TicketSearchQuery query) {
        return ApiResponse.success(ticketQueryService.search(query));
    }

    /**
     * 发车计划详情（预订页使用，公开接口，返回 bookable 标识当前是否可预订）。
     */
    @GetMapping("/schedules/{scheduleId}")
    public ApiResponse<ScheduleView> detail(@PathVariable Long scheduleId) {
        return ApiResponse.success(scheduleService.getPublicDetail(scheduleId));
    }
}
