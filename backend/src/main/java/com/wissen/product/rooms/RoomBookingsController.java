package com.wissen.product.rooms;

import com.wissen.product.apps.PartnerGet;
import com.wissen.product.web.AppException;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Today's bookings, asked from Room Booking at every call. Nothing of them is kept. */
@Slf4j
@RestController
@RequiredArgsConstructor
public class RoomBookingsController {

    private static final Duration WAIT = Duration.ofSeconds(5);

    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private static final Pattern TIME = Pattern.compile("([01][0-9]|2[0-3]):[0-5][0-9]");

    record Booking(String room, String start, String end, String title, String bookedBy) {
    }

    record Bookings(List<Booking> bookings) {
    }

    private final PartnerGet partners;

    @GetMapping("/api/room-bookings/today")
    Bookings today() {
        try {
            return read(partners.body("roombooking", "/api/apps/bookings/today", WAIT));
        } catch (PartnerGet.Failed failure) {
            // A fixed reason only, so no key, name or title gets into the log.
            log.warn("Today's room bookings can't be loaded: {}", failure.getMessage());
            throw new AppException(HttpStatus.BAD_GATEWAY, "ROOM_BOOKINGS_UNAVAILABLE",
                    "Today's bookings can't be loaded.");
        }
    }

    /** All of the answer or none of it: one wrong entry makes the whole list unreadable. */
    private static Bookings read(byte[] body) throws PartnerGet.Failed {
        JsonNode list;
        try {
            list = JSON.readTree(body).path("bookings");
        } catch (JacksonException problem) {
            // Without its message and cause: they quote names and titles.
            throw PartnerGet.Failed.unreadable();
        }
        if (!list.isArray() || !list.values().stream().allMatch(RoomBookingsController::complete)) {
            throw PartnerGet.Failed.unreadable();
        }
        return new Bookings(list.values().stream()
                .map(one -> new Booking(text(one, "room"), text(one, "start"), text(one, "end"),
                        text(one, "title"), text(one, "bookedBy")))
                .toList());
    }

    private static boolean complete(JsonNode booking) {
        return isText(booking, "room", 50) && isTime(booking, "start") && isTime(booking, "end")
                && isText(booking, "title", 100) && isText(booking, "bookedBy", 100);
    }

    private static boolean isText(JsonNode booking, String field, int longest) {
        if (!booking.path(field).isString()) {
            return false;
        }
        String value = text(booking, field);
        return !value.isEmpty() && value.codePointCount(0, value.length()) <= longest;
    }

    private static boolean isTime(JsonNode booking, String field) {
        return booking.path(field).isString() && TIME.matcher(text(booking, field)).matches();
    }

    private static String text(JsonNode booking, String field) {
        return booking.path(field).stringValue();
    }
}
