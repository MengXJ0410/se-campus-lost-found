package com.trainticket.dto;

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
    private long stationCount;
    private long trainCount;
    private long scheduleCount;
    private long upcomingScheduleCount;

    private long orderCount;
    private long paidOrderCount;
    private long pendingOrderCount;
    private long cancelledOrderCount;
    private long refundedOrderCount;
    private long todayOrderCount;
    private long ticketsSold;
    private long todayTicketsSold;

    private BigDecimal totalRevenue;
    private BigDecimal todayRevenue;
    private BigDecimal totalRefundAmount;
    private BigDecimal totalRefundFee;

    private List<TrendPoint> orderTrend = new ArrayList<>();
    private List<NameValue> trainTypeDistribution = new ArrayList<>();
    private List<PopularRoute> popularRoutes = new ArrayList<>();

    @Data
    public static class TrendPoint {
        private LocalDate date;
        private long orderCount;
        private BigDecimal paidAmount;
    }

    @Data
    public static class NameValue {
        private String name;
        private String label;
        private long value;
    }

    @Data
    public static class PopularRoute {
        private String route;
        private long orderCount;
        private long tickets;
        private BigDecimal amount;
    }
}
