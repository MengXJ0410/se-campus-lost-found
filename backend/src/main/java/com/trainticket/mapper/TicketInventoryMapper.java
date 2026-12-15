package com.trainticket.mapper;

import com.trainticket.dto.InventoryView;
import com.trainticket.entity.TicketInventory;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

public interface TicketInventoryMapper {

    TicketInventory findById(Long id);

    TicketInventory findByIdForUpdate(Long id);

    InventoryView findViewById(Long id);

    List<InventoryView> findByScheduleId(Long scheduleId);

    List<InventoryView> findByScheduleIds(@Param("scheduleIds") List<Long> scheduleIds);

    int insertBatch(@Param("inventories") List<TicketInventory> inventories);

    /**
     * 原子扣减库存：仅当可用库存充足时才更新，返回受影响行数。
     */
    int deductStock(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * 原子恢复库存：使用 LEAST 防止恢复后超过定员。
     */
    int restoreStock(@Param("id") Long id, @Param("quantity") int quantity);

    int updatePriceAndStock(@Param("id") Long id, @Param("price") BigDecimal price,
                            @Param("totalStock") int totalStock, @Param("availableStock") int availableStock);
}
