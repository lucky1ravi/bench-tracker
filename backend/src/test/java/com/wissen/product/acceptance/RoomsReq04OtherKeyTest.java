package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The key was changed in Room Booking only. */
class RoomsReq04OtherKeyTest extends RoomsLinked {

    @Test
    void req_4_c_when_room_booking_has_another_key_the_list_cannot_be_loaded() throws Exception {
        roomBooking(exchange -> {
            boolean known = List.of("Bearer another-made-up-key-for-tests-000002")
                    .equals(exchange.getRequestHeaders().get("Authorization"));
            answering(known ? 200 : 401, known ? EXAMPLE : "").to(exchange);
        });

        assertCannotBeLoaded(today(signedIn(Role.RECRUITER)));
        assertThat(RECEIVED).as("one try, no retry").hasSize(1);
    }
}
