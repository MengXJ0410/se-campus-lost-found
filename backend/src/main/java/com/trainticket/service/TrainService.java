package com.trainticket.service;

import com.trainticket.common.BusinessException;
import com.trainticket.common.PageResult;
import com.trainticket.dto.TrainRequest;
import com.trainticket.dto.TrainSeatRequest;
import com.trainticket.dto.TrainView;
import com.trainticket.entity.Station;
import com.trainticket.entity.Train;
import com.trainticket.entity.TrainSeat;
import com.trainticket.enums.TrainType;
import com.trainticket.mapper.StationMapper;
import com.trainticket.mapper.TrainMapper;
import com.trainticket.mapper.TrainSeatMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 列车信息及席别模板管理。修改列车模板仅影响之后新建的发车计划。
 */
@Service
@RequiredArgsConstructor
public class TrainService {

    private final TrainMapper trainMapper;
    private final TrainSeatMapper trainSeatMapper;
    private final StationMapper stationMapper;

    public PageResult<TrainView> search(String keyword, TrainType trainType, Integer status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = trainMapper.countSearch(kw, trainType, status);
        int offset = (safePage - 1) * safeSize;
        List<TrainView> records = total == 0 ? List.of() : trainMapper.search(kw, trainType, status, offset, safeSize);
        fillSeats(records);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public List<TrainView> enabledOptions() {
        List<TrainView> options = trainMapper.findEnabledOptions();
        fillSeats(options);
        return options;
    }

    @Transactional(rollbackFor = Exception.class)
    public TrainView create(TrainRequest request) {
        Train train = new Train();
        applyRequest(train, request, null);
        trainMapper.insert(train);
        saveSeats(train.getId(), request.getSeats());
        return getView(train.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public TrainView update(Long id, TrainRequest request) {
        Train existing = trainMapper.findById(id);
        if (existing == null) {
            throw BusinessException.notFound("列车不存在");
        }
        applyRequest(existing, request, id);
        trainMapper.update(existing);
        // 席别模板整体替换；已生成发车计划的库存为独立快照，不受影响
        trainSeatMapper.deleteByTrainId(id);
        saveSeats(id, request.getSeats());
        return getView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public TrainView updateStatus(Long id, Integer status) {
        requireTrain(id);
        trainMapper.updateStatus(id, status);
        return getView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireTrain(id);
        if (trainMapper.countSchedules(id) > 0) {
            throw BusinessException.conflict("该列车已生成发车计划，无法删除，可改为停用");
        }
        trainMapper.deleteById(id);
    }

    private void applyRequest(Train train, TrainRequest request, Long excludeId) {
        String trainNo = request.getTrainNo().trim().toUpperCase(Locale.ROOT);
        Train sameNo = trainMapper.findByTrainNo(trainNo);
        if (sameNo != null && !sameNo.getId().equals(excludeId)) {
            throw BusinessException.conflict("车次已存在");
        }
        if (request.getStartStationId().equals(request.getEndStationId())) {
            throw BusinessException.badRequest("始发站与终到站不能相同");
        }
        Station start = stationMapper.findById(request.getStartStationId());
        Station end = stationMapper.findById(request.getEndStationId());
        if (start == null) {
            throw BusinessException.badRequest("始发站不存在");
        }
        if (end == null) {
            throw BusinessException.badRequest("终到站不存在");
        }
        LocalDate baseDate = LocalDate.of(2000, 1, 1);
        LocalDateTime depart = baseDate.atTime(request.getDepartTime());
        LocalDateTime arrive = baseDate.plusDays(request.getArriveDayOffset()).atTime(request.getArriveTime());
        long minutes = Duration.between(depart, arrive).toMinutes();
        if (minutes <= 0) {
            throw BusinessException.badRequest("到达时间必须晚于出发时间（跨日车次请将到达日期偏移设为 1）");
        }
        Set<com.trainticket.enums.SeatType> seatTypes = EnumSet.noneOf(com.trainticket.enums.SeatType.class);
        for (TrainSeatRequest seat : request.getSeats()) {
            if (!seatTypes.add(seat.getSeatType())) {
                throw BusinessException.badRequest("席别不能重复：" + seat.getSeatType().getLabel());
            }
        }
        train.setTrainNo(trainNo);
        train.setTrainType(request.getTrainType());
        train.setStartStationId(start.getId());
        train.setEndStationId(end.getId());
        train.setDepartTime(request.getDepartTime());
        train.setArriveTime(request.getArriveTime());
        train.setArriveDayOffset(request.getArriveDayOffset());
        train.setDurationMinutes((int) minutes);
        train.setStatus(request.getStatus());
    }

    private void saveSeats(Long trainId, List<TrainSeatRequest> seats) {
        List<TrainSeat> entities = new ArrayList<>();
        for (TrainSeatRequest seat : seats) {
            TrainSeat entity = new TrainSeat();
            entity.setTrainId(trainId);
            entity.setSeatType(seat.getSeatType());
            entity.setPrice(seat.getPrice().setScale(2, RoundingMode.HALF_UP));
            entity.setDefaultStock(seat.getDefaultStock());
            entities.add(entity);
        }
        trainSeatMapper.insertBatch(entities);
    }

    private TrainView getView(Long id) {
        TrainView view = trainMapper.findViewById(id);
        if (view == null) {
            throw BusinessException.notFound("列车不存在");
        }
        view.setSeats(trainSeatMapper.findByTrainId(id));
        return view;
    }

    private void fillSeats(List<TrainView> views) {
        if (views == null || views.isEmpty()) {
            return;
        }
        List<Long> ids = views.stream().map(TrainView::getId).toList();
        Map<Long, List<TrainSeat>> grouped = trainSeatMapper.findByTrainIds(ids).stream()
                .collect(Collectors.groupingBy(TrainSeat::getTrainId));
        for (TrainView view : views) {
            view.setSeats(grouped.getOrDefault(view.getId(), new ArrayList<>()));
        }
    }

    private Train requireTrain(Long id) {
        Train train = trainMapper.findById(id);
        if (train == null) {
            throw BusinessException.notFound("列车不存在");
        }
        return train;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
