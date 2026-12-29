package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class RoomsReq11FreshTest extends RoomsLinked {

    @Test
    void req_11_a_every_call_asks_room_booking_again() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        Answer first = today(session);
        assertThat(first.status()).as(first.body()).isEqualTo(200);
        assertThat(bookings(first.body())).hasSize(3);

        roomBooking(answering(200, """
                {"bookings":[{"room":"Neem","start":"15:00","end":"16:00","title":"Made later","bookedBy":"Asha"}]}
                """));
        Answer again = today(session);

        assertThat(again.status()).isEqualTo(200);
        assertThat(bookings(again.body())).extracting(one -> one.get("title"))
                .containsExactly("Made later");
        assertThat(RECEIVED).hasSize(2);
    }
}
