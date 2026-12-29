package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoomsReq09ListTest extends RoomsLinked {

    @Test
    void req_9_a_the_list_of_room_booking_comes_through_in_its_order_with_five_fields()
            throws Exception {
        Answer answer = today(signedIn(Role.RECRUITER));

        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
        assertThat(bookings(answer.body())).containsExactlyElementsOf(bookings(EXAMPLE));
    }

    @Test
    void req_9_a_room_booking_is_asked_as_the_agreement_says() throws Exception {
        Answer answer = today(signedIn(Role.RECRUITER));
        assertThat(answer.status()).as(answer.body()).isEqualTo(200);

        assertThat(RECEIVED).hasSize(1);
        Received call = RECEIVED.getFirst();
        assertThat(call.method()).isEqualTo("GET");
        assertThat(call.path()).isEqualTo("/api/apps/bookings/today");
        assertThat(call.query()).isNull();
        assertThat(call.body()).isEmpty();
        assertThat(call.authorization()).isEqualTo(List.of("Bearer " + KEY));
        assertThat(call.cookie()).as("the person's session stays here").isNull();
    }
}
