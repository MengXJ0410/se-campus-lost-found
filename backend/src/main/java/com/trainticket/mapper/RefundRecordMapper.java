package com.trainticket.mapper;

import com.trainticket.entity.RefundRecord;

public interface RefundRecordMapper {

    int insert(RefundRecord record);

    RefundRecord findByOrderId(Long orderId);
}
