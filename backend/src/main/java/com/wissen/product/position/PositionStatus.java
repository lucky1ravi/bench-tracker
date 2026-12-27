package com.wissen.product.position;

import java.util.Arrays;
import java.util.Optional;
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

    /** The status written exactly like this, if there is one. */
    static Optional<PositionStatus> named(String name) {
        return Arrays.stream(values()).filter(one -> one.name().equals(name)).findFirst();
    }
}
