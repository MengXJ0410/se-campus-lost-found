package com.trainticket.service;

import com.trainticket.dto.DashboardResponse;
import com.trainticket.enums.TrainType;
import com.trainticket.mapper.DashboardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端基础业务数据统计。
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int TREND_DAYS = 7;

    private final DashboardMapper dashboardMapper;

    public DashboardResponse getDashboard() {
        DashboardResponse result = dashboardMapper.selectSummary();
        if (result == null) {
            result = new DashboardResponse();
        }
        normalizeAmounts(result);

        // 最近 7 天订单趋势：补齐没有订单的日期
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(TREND_DAYS - 1L);
        Map<LocalDate, DashboardResponse.TrendPoint> rawTrend = new HashMap<>();
        for (DashboardResponse.TrendPoint point : dashboardMapper.selectOrderTrend(start)) {
            rawTrend.put(point.getDate(), point);
        }
        List<DashboardResponse.TrendPoint> trend = new ArrayList<>();
        for (int i = 0; i < TREND_DAYS; i++) {
            LocalDate date = start.plusDays(i);
            DashboardResponse.TrendPoint point = rawTrend.get(date);
            if (point == null) {
                point = new DashboardResponse.TrendPoint();
                point.setDate(date);
                point.setOrderCount(0);
                point.setPaidAmount(BigDecimal.ZERO);
            } else if (point.getPaidAmount() == null) {
                point.setPaidAmount(BigDecimal.ZERO);
            }
            trend.add(point);
        }
        result.setOrderTrend(trend);

        // 各列车类型已售车票分布
        Map<String, Long> soldByType = new HashMap<>();
        for (DashboardResponse.NameValue item : dashboardMapper.selectTrainTypeTickets()) {
            soldByType.put(item.getName(), item.getValue());
        }
        List<DashboardResponse.NameValue> distribution = new ArrayList<>();
        for (TrainType type : TrainType.values()) {
            long value = soldByType.getOrDefault(type.name(), 0L);
            if (value > 0) {
                DashboardResponse.NameValue item = new DashboardResponse.NameValue();
                item.setName(type.name());
                item.setLabel(type.getLabel());
                item.setValue(value);
                distribution.add(item);
            }
        }
        distribution.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        result.setTrainTypeDistribution(distribution);
        result.setPopularRoutes(dashboardMapper.selectPopularRoutes());
        return result;
    }

    private void normalizeAmounts(DashboardResponse result) {
        if (result.getTotalRevenue() == null) {
            result.setTotalRevenue(BigDecimal.ZERO);
        }
        if (result.getTodayRevenue() == null) {
            result.setTodayRevenue(BigDecimal.ZERO);
        }
        if (result.getTotalRefundAmount() == null) {
            result.setTotalRefundAmount(BigDecimal.ZERO);
        }
        if (result.getTotalRefundFee() == null) {
            result.setTotalRefundFee(BigDecimal.ZERO);
        }
    }
}
