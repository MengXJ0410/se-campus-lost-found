package com.campuslostfound.mapper;

import com.campuslostfound.dto.DashboardResponse;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

public interface DashboardMapper {

    DashboardResponse selectSummary();

    List<DashboardResponse.TrendPoint> selectPostTrend(@Param("startDate") LocalDate startDate);

    List<DashboardResponse.NameValue> selectCategoryDistribution();

    List<DashboardResponse.HotLocation> selectHotLocations(@Param("limit") int limit);
}
