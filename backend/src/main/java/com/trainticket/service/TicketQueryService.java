package com.trainticket.service;

import com.trainticket.common.BusinessException;
import com.trainticket.common.PageResult;
import com.trainticket.dto.ScheduleView;
import com.trainticket.dto.TicketSearchQuery;
import com.trainticket.mapper.TrainScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * 用户端车票综合查询。
 */
@Service
@RequiredArgsConstructor
public class TicketQueryService {

    private final TrainScheduleMapper scheduleMapper;
    private final ScheduleViewAssembler assembler;

    public PageResult<ScheduleView> search(TicketSearchQuery query) {
        if (query.getFromStationId().equals(query.getToStationId())) {
            throw BusinessException.badRequest("出发站和到达站不能相同");
        }
        if (query.getDate().isBefore(LocalDate.now())) {
            throw BusinessException.badRequest("乘车日期不能早于今天");
        }
        if (query.getMinPrice() != null && query.getMaxPrice() != null
                && query.getMinPrice().compareTo(query.getMaxPrice()) > 0) {
            throw BusinessException.badRequest("最低价格不能高于最高价格");
        }
        String sort = normalizeSort(query.getSort());
        int page = query.getPage() == null ? 1 : Math.max(query.getPage(), 1);
        int size = query.getSize() == null ? 10 : Math.min(Math.max(query.getSize(), 1), 50);
        int offset = (page - 1) * size;

        long total = scheduleMapper.countTickets(query.getFromStationId(), query.getToStationId(),
                query.getDate(), query.getTrainType(), query.getMinPrice(), query.getMaxPrice());
        List<ScheduleView> records = total == 0 ? List.of()
                : scheduleMapper.searchTickets(query.getFromStationId(), query.getToStationId(),
                query.getDate(), query.getTrainType(), query.getMinPrice(), query.getMaxPrice(),
                sort, offset, size);
        assembler.fill(records);
        return PageResult.of(records, total, page, size);
    }

    private String normalizeSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return "departTime";
        }
        switch (sort.trim().toLowerCase(Locale.ROOT)) {
            case "departtime", "depart_time", "depart":
                return "departTime";
            case "duration":
                return "duration";
            case "price":
                return "price";
            default:
                throw BusinessException.badRequest("不支持的排序方式");
        }
    }
}
