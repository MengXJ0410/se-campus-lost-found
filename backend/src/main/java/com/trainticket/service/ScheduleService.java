package com.trainticket.service;

import com.trainticket.common.BusinessException;
import com.trainticket.common.PageResult;
import com.trainticket.dto.InventoryUpdateRequest;
import com.trainticket.dto.InventoryView;
import com.trainticket.dto.ScheduleCreateRequest;
import com.trainticket.dto.ScheduleView;
import com.trainticket.entity.TicketInventory;
import com.trainticket.entity.Train;
import com.trainticket.entity.TrainSchedule;
import com.trainticket.entity.TrainSeat;
import com.trainticket.enums.ScheduleStatus;
import com.trainticket.mapper.TicketInventoryMapper;
import com.trainticket.mapper.TicketOrderMapper;
import com.trainticket.mapper.TrainMapper;
import com.trainticket.mapper.TrainScheduleMapper;
import com.trainticket.mapper.TrainSeatMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 发车计划管理、计划库存/票价调整。
 */
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final TrainScheduleMapper scheduleMapper;
    private final TrainMapper trainMapper;
    private final TrainSeatMapper trainSeatMapper;
    private final TicketInventoryMapper inventoryMapper;
    private final TicketOrderMapper orderMapper;
    private final ScheduleViewAssembler assembler;

    public ScheduleView getPublicDetail(Long id) {
        ScheduleView view = scheduleMapper.findViewByPublicId(id);
        if (view == null) {
            throw BusinessException.notFound("发车计划不存在");
        }
        return assembler.fill(view);
    }

    public ScheduleView getAdminDetail(Long id) {
        ScheduleView view = scheduleMapper.findViewByAdminId(id);
        if (view == null) {
            throw BusinessException.notFound("发车计划不存在");
        }
        return assembler.fill(view);
    }

    public PageResult<ScheduleView> searchAdmin(String trainNo, LocalDate date, ScheduleStatus status,
                                                int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(trainNo);
        long total = scheduleMapper.countAdmin(kw, date, status);
        int offset = (safePage - 1) * safeSize;
        List<ScheduleView> records = total == 0 ? List.of()
                : scheduleMapper.searchAdmin(kw, date, status, offset, safeSize);
        assembler.fill(records);
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Transactional(rollbackFor = Exception.class)
    public ScheduleView create(ScheduleCreateRequest request) {
        Train train = trainMapper.findById(request.getTrainId());
        if (train == null) {
            throw BusinessException.notFound("列车不存在");
        }
        if (!Integer.valueOf(1).equals(train.getStatus())) {
            throw BusinessException.badRequest("该列车已停用，无法创建发车计划");
        }
        LocalDate date = request.getScheduleDate();
        LocalDateTime depart = date.atTime(train.getDepartTime());
        LocalDateTime arrive = date.plusDays(train.getArriveDayOffset()).atTime(train.getArriveTime());
        if (!depart.isAfter(LocalDateTime.now())) {
            throw BusinessException.badRequest("发车时间已过，无法创建该发车计划");
        }
        if (scheduleMapper.findByTrainIdAndDepart(train.getId(), depart) != null) {
            throw BusinessException.conflict("该列车当日已存在发车计划，请勿重复创建");
        }
        List<TrainSeat> seats = trainSeatMapper.findByTrainId(train.getId());
        if (seats.isEmpty()) {
            throw BusinessException.badRequest("该列车尚未配置席别，无法创建发车计划");
        }
        TrainSchedule schedule = new TrainSchedule();
        schedule.setTrainId(train.getId());
        schedule.setTrainNo(train.getTrainNo());
        schedule.setTrainType(train.getTrainType());
        schedule.setStartStationId(train.getStartStationId());
        schedule.setEndStationId(train.getEndStationId());
        schedule.setDepartDatetime(depart);
        schedule.setArriveDatetime(arrive);
        schedule.setStatus(ScheduleStatus.OPEN);
        scheduleMapper.insert(schedule);

        List<TicketInventory> inventories = new ArrayList<>();
        for (TrainSeat seat : seats) {
            TicketInventory inventory = new TicketInventory();
            inventory.setScheduleId(schedule.getId());
            inventory.setSeatType(seat.getSeatType());
            inventory.setPrice(seat.getPrice().setScale(2, RoundingMode.HALF_UP));
            inventory.setTotalStock(seat.getDefaultStock());
            inventory.setAvailableStock(seat.getDefaultStock());
            inventories.add(inventory);
        }
        inventoryMapper.insertBatch(inventories);
        return getAdminDetail(schedule.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public ScheduleView updateStatus(Long id, ScheduleStatus targetStatus) {
        TrainSchedule schedule = scheduleMapper.findById(id);
        if (schedule == null) {
            throw BusinessException.notFound("发车计划不存在");
        }
        if (schedule.getStatus() == targetStatus) {
            return getAdminDetail(id);
        }
        if (targetStatus == ScheduleStatus.CANCELLED && orderMapper.countActiveByScheduleId(id) > 0) {
            throw BusinessException.conflict("该发车计划存在待支付或已支付订单，无法停运；请先处理相关订单");
        }
        if (targetStatus == ScheduleStatus.OPEN && !schedule.getDepartDatetime().isAfter(LocalDateTime.now())) {
            throw BusinessException.badRequest("已发车的计划不能恢复为售票中");
        }
        scheduleMapper.updateStatus(id, targetStatus);
        return getAdminDetail(id);
    }

    /**
     * 调整票价与定员。使用 READ_COMMITTED + 行锁保证与下单并发时库存账实一致：
     * 可用库存始终等于“新定员 - 待支付/已支付订单占用量”。
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryView updateInventory(Long scheduleId, Long inventoryId, InventoryUpdateRequest request) {
        TrainSchedule schedule = scheduleMapper.findById(scheduleId);
        if (schedule == null) {
            throw BusinessException.notFound("发车计划不存在");
        }
        if (schedule.getStatus() == ScheduleStatus.CANCELLED) {
            throw BusinessException.badRequest("已停运的发车计划不能调整库存");
        }
        TicketInventory inventory = inventoryMapper.findByIdForUpdate(inventoryId);
        if (inventory == null || !scheduleId.equals(inventory.getScheduleId())) {
            throw BusinessException.notFound("库存记录不存在");
        }
        long reserved = orderMapper.sumReservedByInventoryId(inventoryId);
        if (request.getTotalStock() < reserved) {
            throw BusinessException.conflict("定员不能小于当前有效订单占用量（" + reserved + " 张）");
        }
        int available = (int) (request.getTotalStock() - reserved);
        BigDecimal price = request.getPrice().setScale(2, RoundingMode.HALF_UP);
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("票价必须大于 0");
        }
        inventoryMapper.updatePriceAndStock(inventoryId, price, request.getTotalStock(), available);
        return inventoryMapper.findViewById(inventoryId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        TrainSchedule schedule = scheduleMapper.findById(id);
        if (schedule == null) {
            throw BusinessException.notFound("发车计划不存在");
        }
        if (orderMapper.countByScheduleId(id) > 0) {
            throw BusinessException.conflict("该发车计划已存在关联订单，无法删除，可改为停售或停运");
        }
        scheduleMapper.deleteById(id);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
