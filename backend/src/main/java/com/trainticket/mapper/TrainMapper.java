package com.trainticket.mapper;

import com.trainticket.dto.TrainView;
import com.trainticket.entity.Train;
import com.trainticket.enums.TrainType;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TrainMapper {

    Train findById(Long id);

    Train findByTrainNo(String trainNo);

    int insert(Train train);

    int update(Train train);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int deleteById(Long id);

    long countSchedules(Long trainId);

    TrainView findViewById(Long id);

    List<TrainView> search(@Param("keyword") String keyword, @Param("trainType") TrainType trainType,
                           @Param("status") Integer status,
                           @Param("offset") int offset, @Param("size") int size);

    long countSearch(@Param("keyword") String keyword, @Param("trainType") TrainType trainType,
                     @Param("status") Integer status);

    List<TrainView> findEnabledOptions();
}
