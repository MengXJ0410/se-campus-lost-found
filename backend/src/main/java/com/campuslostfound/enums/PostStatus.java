package com.campuslostfound.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PostStatus {
    PENDING_REVIEW("待审核"),
    PUBLISHED("公示中"),
    RESERVED("交接中"),
    COMPLETED("已完成"),
    REJECTED("审核驳回"),
    OFF_SHELF("已下架");

    private final String label;
}
