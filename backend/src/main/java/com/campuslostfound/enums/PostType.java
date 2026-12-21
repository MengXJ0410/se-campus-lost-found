package com.campuslostfound.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PostType {
    LOST("寻物启事"),
    FOUND("失物招领");

    private final String label;
}
