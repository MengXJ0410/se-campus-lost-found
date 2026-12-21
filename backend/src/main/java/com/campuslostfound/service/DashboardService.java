package com.campuslostfound.service;

import com.campuslostfound.dto.DashboardResponse;
import com.campuslostfound.mapper.DashboardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

        // 招领成功率 = 已完成信息数 /（公示中 + 交接中 + 已完成信息数）× 100
        long validPosts = result.getPublishedPostCount() + result.getReservedPostCount() + result.getCompletedPostCount();
        BigDecimal successRate;
        if (validPosts <= 0) {
            successRate = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        } else {
            successRate = BigDecimal.valueOf(result.getCompletedPostCount())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(validPosts), 2, RoundingMode.HALF_UP);
        }
        result.setSuccessRate(successRate);

        // 最近 7 天发帖/认领/完成趋势：合并 UNION ALL 结果并补齐无数据日期
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(TREND_DAYS - 1L);
        Map<LocalDate, DashboardResponse.TrendPoint> merged = new HashMap<>();
        for (DashboardResponse.TrendPoint raw : dashboardMapper.selectPostTrend(start)) {
            DashboardResponse.TrendPoint point = merged.computeIfAbsent(raw.getDate(), date -> {
                DashboardResponse.TrendPoint item = new DashboardResponse.TrendPoint();
                item.setDate(date);
                return item;
            });
            point.setPostCount(point.getPostCount() + raw.getPostCount());
            point.setClaimCount(point.getClaimCount() + raw.getClaimCount());
            point.setCompletedCount(point.getCompletedCount() + raw.getCompletedCount());
        }
        List<DashboardResponse.TrendPoint> trend = new ArrayList<>();
        for (int i = 0; i < TREND_DAYS; i++) {
            LocalDate date = start.plusDays(i);
            DashboardResponse.TrendPoint point = merged.get(date);
            if (point == null) {
                point = new DashboardResponse.TrendPoint();
                point.setDate(date);
                point.setPostCount(0);
                point.setClaimCount(0);
                point.setCompletedCount(0);
            }
            trend.add(point);
        }
        result.setPostTrend(trend);

        List<DashboardResponse.NameValue> categories = dashboardMapper.selectCategoryDistribution();
        for (DashboardResponse.NameValue item : categories) {
            item.setLabel(item.getName());
        }
        result.setCategoryDistribution(categories);
        result.setHotLocations(dashboardMapper.selectHotLocations(5));
        return result;
    }
}
