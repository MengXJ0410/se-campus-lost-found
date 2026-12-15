package com.trainticket.unit;

import com.trainticket.common.BusinessException;
import com.trainticket.common.PageResult;
import com.trainticket.dto.ScheduleView;
import com.trainticket.dto.TicketSearchQuery;
import com.trainticket.mapper.TrainScheduleMapper;
import com.trainticket.service.ScheduleViewAssembler;
import com.trainticket.service.TicketQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 车票查询条件校验与排序归一化的单元测试。
 */
@ExtendWith(MockitoExtension.class)
class TicketQueryServiceTest {

    @Mock
    private TrainScheduleMapper scheduleMapper;
    @Mock
    private ScheduleViewAssembler assembler;

    private TicketQueryService queryService;

    @BeforeEach
    void setUp() {
        queryService = new TicketQueryService(scheduleMapper, assembler);
    }

    private TicketSearchQuery validQuery() {
        TicketSearchQuery query = new TicketSearchQuery();
        query.setFromStationId(1L);
        query.setToStationId(2L);
        query.setDate(LocalDate.now().plusDays(1));
        return query;
    }

    @Test
    @DisplayName("出发站与到达站相同时应拒绝查询")
    void shouldRejectSameStation() {
        TicketSearchQuery query = validQuery();
        query.setToStationId(1L);
        BusinessException ex = assertThrows(BusinessException.class, () -> queryService.search(query));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("不能相同"));
        verifyNoInteractions(scheduleMapper);
    }

    @Test
    @DisplayName("乘车日期早于今天时应拒绝查询")
    void shouldRejectPastDate() {
        TicketSearchQuery query = validQuery();
        query.setDate(LocalDate.now().minusDays(1));
        BusinessException ex = assertThrows(BusinessException.class, () -> queryService.search(query));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("不能早于今天"));
        verifyNoInteractions(scheduleMapper);
    }

    @Test
    @DisplayName("最低价高于最高价时应拒绝查询")
    void shouldRejectInvalidPriceRange() {
        TicketSearchQuery query = validQuery();
        query.setMinPrice(new BigDecimal("600"));
        query.setMaxPrice(new BigDecimal("100"));
        BusinessException ex = assertThrows(BusinessException.class, () -> queryService.search(query));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("最低价格不能高于最高价格"));
        verifyNoInteractions(scheduleMapper);
    }

    @Test
    @DisplayName("不支持的排序方式应拒绝查询")
    void shouldRejectUnsupportedSort() {
        TicketSearchQuery query = validQuery();
        query.setSort("unknown");
        BusinessException ex = assertThrows(BusinessException.class, () -> queryService.search(query));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("排序方式"));
    }

    @Test
    @DisplayName("排序参数应忽略大小写并归一化传给 Mapper")
    void shouldNormalizeSortAndReturnEmptyPage() {
        TicketSearchQuery query = validQuery();
        query.setSort("PRICE");
        when(scheduleMapper.countTickets(eq(1L), eq(2L), eq(query.getDate()), eq(null), eq(null), eq(null)))
                .thenReturn(0L);

        PageResult<ScheduleView> page = queryService.search(query);

        assertEquals(0, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
        verify(scheduleMapper).countTickets(eq(1L), eq(2L), eq(query.getDate()), eq(null), eq(null), eq(null));
    }
}
