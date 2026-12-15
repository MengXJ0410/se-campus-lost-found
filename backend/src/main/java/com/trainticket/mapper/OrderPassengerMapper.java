package com.trainticket.mapper;

import com.trainticket.entity.OrderPassenger;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface OrderPassengerMapper {

    int insertBatch(@Param("passengers") List<OrderPassenger> passengers);

    List<OrderPassenger> findByOrderId(Long orderId);

    List<OrderPassenger> findByOrderIds(@Param("orderIds") List<Long> orderIds);
}
