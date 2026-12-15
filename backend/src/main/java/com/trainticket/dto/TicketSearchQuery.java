package com.trainticket.dto;

import com.trainticket.enums.TrainType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 车票综合查询条件。
 */
@Data
public class TicketSearchQuery {

    @NotNull(message = "请选择出发站")
    private Long fromStationId;

    @NotNull(message = "请选择到达站")
    private Long toStationId;

    @NotNull(message = "请选择乘车日期")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    private TrainType trainType;

    @DecimalMin(value = "0", message = "最低价格不能小于 0")
    private BigDecimal minPrice;

    @DecimalMin(value = "0", message = "最高价格不能小于 0")
    private BigDecimal maxPrice;

    /**
     * 排序方式：departTime（默认）、duration、price
     */
    private String sort = "departTime";

    @Min(value = 1, message = "页码必须大于 0")
    private Integer page = 1;

    @Min(value = 1, message = "每页条数必须大于 0")
    @Max(value = 50, message = "每页条数不能超过 50")
    private Integer size = 10;
}
