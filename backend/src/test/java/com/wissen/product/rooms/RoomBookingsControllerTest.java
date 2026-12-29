package com.wissen.product.rooms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.wissen.product.apps.PartnerGet;
import com.wissen.product.web.AppException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RoomBookingsControllerTest {

    private static RoomBookingsController answering(String field, String value) throws Exception {
        String body = """
                {"bookings": [{"room": "Neem", "start": "09:00", "end": "09:30",
                  "title": "Standup", "bookedBy": "Asha"}]}
                """.replaceFirst("(\"" + field + "\": )\"[^\"]*\"", "$1\"" + value + "\"");
        PartnerGet partners = mock(PartnerGet.class);
        when(partners.body(any(), any(), any())).thenReturn(body.getBytes(StandardCharsets.UTF_8));
        return new RoomBookingsController(partners);
    }

    @ParameterizedTest
    @CsvSource({"room,51", "title,101", "bookedBy,101", "room,0", "title,0", "bookedBy,0"})
    void a_text_outside_the_agreed_length_makes_the_answer_unreadable(String field, int length)
            throws Exception {
        RoomBookingsController rooms = answering(field, "a".repeat(length));

        assertThatThrownBy(rooms::today).isInstanceOf(AppException.class);
    }

    @ParameterizedTest
    @CsvSource({"start,9:00", "start,24:00", "end,09:60", "end,2026-12-29T09:30"})
    void a_time_in_another_form_makes_the_answer_unreadable(String field, String time)
            throws Exception {
        RoomBookingsController rooms = answering(field, time);

        assertThatThrownBy(rooms::today).isInstanceOf(AppException.class);
    }

    @Test
    void the_longest_agreed_texts_are_taken() throws Exception {
        // A character outside the basic plane counts as one.
        assertThat(answering("title", "😀".repeat(100)).today().bookings()).hasSize(1);
        assertThat(answering("room", "a".repeat(50)).today().bookings()).hasSize(1);
    }
}
