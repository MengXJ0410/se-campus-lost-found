package com.trainticket.mapper;

import com.trainticket.entity.TrainSeat;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TrainSeatMapper {

    List<TrainSeat> findByTrainId(Long trainId);

    List<TrainSeat> findByTrainIds(@Param("trainIds") List<Long> trainIds);

    int insertBatch(@Param("seats") List<TrainSeat> seats);

    int deleteByTrainId(Long trainId);
}
