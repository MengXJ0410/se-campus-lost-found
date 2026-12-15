package com.trainticket.mapper;

import com.trainticket.dto.ScheduleView;
import com.trainticket.entity.TrainSchedule;
import com.trainticket.enums.ScheduleStatus;
import com.trainticket.enums.TrainType;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface TrainScheduleMapper {

    TrainSchedule findById(Long id);

    TrainSchedule findByTrainIdAndDepart(@Param("trainId") Long trainId,
                                         @Param("departDatetime") LocalDateTime departDatetime);

    int insert(TrainSchedule schedule);

    int updateStatus(@Param("id") Long id, @Param("status") ScheduleStatus status);

    int deleteById(Long id);

    long countByTrainId(Long trainId);

    ScheduleView findViewByAdminId(Long id);

    ScheduleView findViewByPublicId(Long id);

    List<ScheduleView> searchAdmin(@Param("trainNo") String trainNo, @Param("date") LocalDate date,
                                   @Param("status") ScheduleStatus status,
                                   @Param("offset") int offset, @Param("size") int size);

    long countAdmin(@Param("trainNo") String trainNo, @Param("date") LocalDate date,
                    @Param("status") ScheduleStatus status);

    List<ScheduleView> searchTickets(@Param("fromStationId") Long fromStationId,
                                     @Param("toStationId") Long toStationId,
                                     @Param("date") LocalDate date,
                                     @Param("trainType") TrainType trainType,
                                     @Param("minPrice") BigDecimal minPrice,
                                     @Param("maxPrice") BigDecimal maxPrice,
                                     @Param("sort") String sort,
                                     @Param("offset") int offset, @Param("size") int size);

    long countTickets(@Param("fromStationId") Long fromStationId,
                      @Param("toStationId") Long toStationId,
                      @Param("date") LocalDate date,
                      @Param("trainType") TrainType trainType,
                      @Param("minPrice") BigDecimal minPrice,
                      @Param("maxPrice") BigDecimal maxPrice);
}
