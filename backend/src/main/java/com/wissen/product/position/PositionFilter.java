package com.wissen.product.position;

import com.wissen.product.web.AppException;
import com.wissen.product.web.CleanText;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/** Which positions are asked for. A null value filters nothing. */
record PositionFilter(PositionStatus status, UUID skill, String locationKey) {

    /** An empty text filters nothing. */
    static PositionFilter of(String status, String skill, String location) {
        String place = CleanText.of(location)
                .orElseThrow(() -> unreadable("There is no such location."));
        return new PositionFilter(
                status.isEmpty() ? null : PositionStatus.named(status)
                        .orElseThrow(() -> unreadable("There is no such status.")),
                skill.isEmpty() ? null : PositionRules.id(skill)
                        .orElseThrow(() -> unreadable("There is no such skill.")),
                place.isEmpty() ? null : CleanText.key(place));
    }

    private static AppException unreadable(String why) {
        return new AppException(HttpStatus.BAD_REQUEST, why);
    }
}
