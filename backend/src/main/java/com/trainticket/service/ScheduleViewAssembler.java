package com.trainticket.service;

import com.trainticket.dto.InventoryView;
import com.trainticket.dto.ScheduleView;
import com.trainticket.enums.ScheduleStatus;
import com.trainticket.mapper.TicketInventoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 为发车计划视图装配各席别库存，并计算最低可售票价、余票合计与是否可预订。
 */
@Component
@RequiredArgsConstructor
public class ScheduleViewAssembler {

    private final TicketInventoryMapper inventoryMapper;

    public ScheduleView fill(ScheduleView view) {
        if (view == null) {
            return null;
        }
        List<InventoryView> inventories = inventoryMapper.findByScheduleId(view.getId());
        apply(view, inventories, LocalDateTime.now());
        return view;
    }

    public List<ScheduleView> fill(List<ScheduleView> views) {
        if (views == null || views.isEmpty()) {
            return views;
        }
        List<Long> ids = views.stream().map(ScheduleView::getId).toList();
        Map<Long, List<InventoryView>> grouped = inventoryMapper.findByScheduleIds(ids).stream()
                .collect(Collectors.groupingBy(InventoryView::getScheduleId));
        LocalDateTime now = LocalDateTime.now();
        for (ScheduleView view : views) {
            apply(view, grouped.getOrDefault(view.getId(), List.of()), now);
        }
        return views;
    }

    private void apply(ScheduleView view, List<InventoryView> inventories, LocalDateTime now) {
        List<InventoryView> seats = inventories == null ? new ArrayList<>() : new ArrayList<>(inventories);
        view.setInventories(seats);
        int totalAvailable = 0;
        BigDecimal minPrice = null;
        for (InventoryView item : seats) {
            int available = item.getAvailableStock() == null ? 0 : item.getAvailableStock();
            totalAvailable += available;
            if (available > 0 && item.getPrice() != null
                    && (minPrice == null || item.getPrice().compareTo(minPrice) < 0)) {
                minPrice = item.getPrice();
            }
        }
        view.setTotalAvailable(totalAvailable);
        view.setMinPrice(minPrice);
        boolean open = view.getStatus() == ScheduleStatus.OPEN;
        boolean future = view.getDepartDatetime() != null && view.getDepartDatetime().isAfter(now);
        view.setBookable(open && future && totalAvailable > 0);
    }
}
