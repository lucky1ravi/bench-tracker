package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import org.junit.jupiter.api.Test;

class RoomsReq12EmptyTest extends RoomsLinked {

    @Test
    void req_12_a_an_empty_list_is_an_answer_and_no_failure() throws Exception {
        roomBooking(answering(200, "{\"bookings\":[]}"));

        Answer answer = today(signedIn(Role.RECRUITER));

        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
        assertThat(bookings(answer.body())).isEmpty();
    }
}
