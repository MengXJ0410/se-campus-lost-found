package com.campuslostfound.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理端基础业务数据统计。
 */
@Data
public class DashboardResponse {

    private long userCount;
    private long activeUserCount;
    private long categoryCount;
    private long locationCount;

    private long postCount;
    private long publishedPostCount;
    private long reservedPostCount;
    private long completedPostCount;
    private long pendingPostCount;
    private long lostPostCount;
    private long foundPostCount;
    private long todayPostCount;

    private long claimCount;
    private long pendingClaimCount;
    private long approvedClaimCount;
    private long completedClaimCount;
    private long rejectedClaimCount;
    private long cancelledClaimCount;
    private long todayClaimCount;

    /**
     * 招领成功率（%）= 已完成信息数 /（公示中 + 交接中 + 已完成信息数）× 100，保留两位小数。
     */
    private BigDecimal successRate;

    private List<TrendPoint> postTrend = new ArrayList<>();
    private List<NameValue> categoryDistribution = new ArrayList<>();
    private List<HotLocation> hotLocations = new ArrayList<>();

    @Data
    public static class TrendPoint {
        private LocalDate date;
        private long postCount;
        private long claimCount;
        private long completedCount;
    }

    @Data
    public static class NameValue {
        private String name;
        private String label;
        private long value;
    }

    @Data
    public static class HotLocation {
        private String name;
        private String area;
        private long postCount;
        private long lostCount;
        private long foundCount;
    }
}
