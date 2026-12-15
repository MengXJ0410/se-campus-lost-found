package com.trainticket.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TrainType {
    HIGH_SPEED("高铁"),
    INTERCITY("城际"),
    BULLET("动车"),
    DIRECT("直达"),
    EXPRESS("特快"),
    FAST("快速");

    private final String label;
}
