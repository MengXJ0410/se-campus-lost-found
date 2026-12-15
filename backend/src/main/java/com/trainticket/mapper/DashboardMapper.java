package com.trainticket.mapper;

import com.trainticket.dto.DashboardResponse;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

public interface DashboardMapper {

    DashboardResponse selectSummary();

    List<DashboardResponse.TrendPoint> selectOrderTrend(@Param("startDate") LocalDate startDate);

    List<DashboardResponse.NameValue> selectTrainTypeTickets();

    List<DashboardResponse.PopularRoute> selectPopularRoutes();
}
