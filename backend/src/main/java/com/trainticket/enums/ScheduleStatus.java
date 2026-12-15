package com.trainticket.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ScheduleStatus {
    OPEN("售票中"),
    SUSPENDED("停售"),
    CANCELLED("停运");

    private final String label;
}
