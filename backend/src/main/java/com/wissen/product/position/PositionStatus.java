package com.wissen.product.position;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Where a position stands. The label is what people read. */
@Getter
@RequiredArgsConstructor
public enum PositionStatus {

    OPEN("open"),
    ON_HOLD("on hold"),
    FILLED("filled"),
    CANCELLED("cancelled");

    private final String label;
}
