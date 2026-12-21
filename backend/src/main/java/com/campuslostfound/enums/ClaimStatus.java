package com.campuslostfound.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ClaimStatus {
    PENDING("待审核"),
    APPROVED("待交接"),
    REJECTED("已驳回"),
    CANCELLED("已撤销"),
    COMPLETED("已完成");

    private final String label;
}
