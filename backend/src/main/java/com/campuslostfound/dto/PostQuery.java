package com.campuslostfound.dto;

import com.campuslostfound.enums.PostType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 失物/招领信息综合查询条件。
 */
@Data
public class PostQuery {

    private String keyword;

    private PostType postType;

    private Long categoryId;

    private Long locationId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateTo;

    /**
     * 排序方式：latest（默认，按发布时间倒序）、eventTime（按发生时间倒序）
     */
    private String sort = "latest";

    @Min(value = 1, message = "页码必须大于 0")
    private Integer page = 1;

    @Min(value = 1, message = "每页条数必须大于 0")
    @Max(value = 50, message = "每页条数不能超过 50")
    private Integer size = 12;
}
