package com.trainticket.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
@AllArgsConstructor
public enum SeatType {
    BUSINESS_CLASS("商务座", 1),
    FIRST_CLASS("一等座", 2),
    SECOND_CLASS("二等座", 3),
    SOFT_SLEEPER("软卧", 4),
    HARD_SLEEPER("硬卧", 5),
    HARD_SEAT("硬座", 6);

    private final String label;
    private final int displayOrder;

    public static List<SeatType> ordered() {
        return Arrays.stream(values())
                .sorted((a, b) -> Integer.compare(a.displayOrder, b.displayOrder))
                .toList();
    }
}
