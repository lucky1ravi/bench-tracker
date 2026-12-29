package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.wissen.product.account.Role;
import com.wissen.product.auth.SignedInUser;
import org.junit.jupiter.api.Test;

class RoomsReq10WhoTest extends RoomsLinked {

    @Test
    void req_10_a_a_delivery_manager_gets_the_bookings() throws Exception {
        Answer answer = today(signedIn(Role.DELIVERY_MANAGER));

        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
        assertThat(bookings(answer.body())).hasSize(3);
    }

    @Test
    void req_10_a_an_admin_gets_the_bookings() throws Exception {
        Answer answer = today(signedIn(Role.ADMIN));

        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
        assertThat(bookings(answer.body())).hasSize(3);
    }

    @Test
    void req_10_b_a_member_is_refused_and_room_booking_is_not_asked() throws Exception {
        Answer answer = today(signedIn(Role.MEMBER));

        assertThat(answer.status()).as(answer.body()).isEqualTo(403);
        assertThat(answer.body()).doesNotContain("bookedBy", "Standup");
        assertThat(RECEIVED).isEmpty();
    }

    @Test
    void req_10_c_a_deactivated_person_gets_nothing_from_the_next_call_on() throws Exception {
        SignedInUser admin = company("Rooms");
        Member recruiter = member(admin, "RECRUITER");
        assertThat(today(recruiter.session()).status()).isEqualTo(200);
        assertThat(action(admin, recruiter.id(), "deactivate").ok()).isTrue();
        RECEIVED.clear();

        Answer answer = today(recruiter.session());

        assertThat(answer.status()).isEqualTo(401);
        assertThat(answer.body()).doesNotContain("bookedBy", "Standup");
        assertThat(RECEIVED).isEmpty();
    }

    /** Signed out, then no right, then the call to Room Booking: each is met in this order. */
    @Test
    void req_10_c_who_asks_is_checked_before_room_booking_is_asked() throws Exception {
        roomBooking(answering(401, ""));

        assertThat(send(get(CALL)).status()).as("signed out").isEqualTo(401);
        assertThat(today(signedIn(Role.MEMBER)).status()).as("a member").isEqualTo(403);
        assertThat(RECEIVED).isEmpty();
        assertThat(today(signedIn(Role.RECRUITER)).status()).as("a recruiter").isNotIn(401, 403);
        assertThat(RECEIVED).hasSize(1);
    }
}
