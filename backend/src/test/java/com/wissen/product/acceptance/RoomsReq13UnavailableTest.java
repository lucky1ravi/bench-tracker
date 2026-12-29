package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.wissen.product.account.Role;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class RoomsReq13UnavailableTest extends RoomsLinked {

    @Test
    void req_13_a_no_answer_within_5_seconds_is_given_up() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        CountDownLatch done = new CountDownLatch(1);
        roomBooking(exchange -> {
            try {
                done.await(20, TimeUnit.SECONDS);
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
            }
            answering(200, EXAMPLE).to(exchange);
        });
        try {
            long start = System.nanoTime();
            Answer answer = today(session);
            Duration took = Duration.ofNanos(System.nanoTime() - start);

            assertCannotBeLoaded(answer);
            // Five seconds, and room for a slow test machine. Ten is too long.
            assertThat(took).isLessThan(Duration.ofSeconds(9));
        } finally {
            done.countDown();
        }
    }

    @Test
    void req_13_a_positions_still_answer_while_room_booking_refuses() throws Exception {
        roomBooking(answering(401, ""));
        MockHttpSession session = signedIn(Role.RECRUITER);
        today(session);

        assertThat(send(get("/api/positions").session(session)).status()).isEqualTo(200);
    }

    @Test
    void req_13_b_a_refused_call_gives_no_earlier_list() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        assertThat(today(session).status()).isEqualTo(200);

        roomBooking(answering(401, ""));

        assertCannotBeLoaded(today(session));
    }

    @Test
    void req_13_c_an_error_of_room_booking_gives_the_one_failure() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        for (int status : new int[] {404, 500, 503}) {
            roomBooking(answering(status, "{\"detail\":\"no\"}"));
            assertCannotBeLoaded(today(session));
        }
    }

    @Test
    void req_13_c_an_unreadable_answer_gives_no_partial_list() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        String[] unreadable = {
            "<html>Sign in</html>",
            EXAMPLE.substring(0, EXAMPLE.length() / 2),
            "{}",
            "{\"bookings\":null}",
            // The second entry has no booker.
            EXAMPLE.replace(", \"bookedBy\": \"Ravi\"", ""),
        };
        for (String body : unreadable) {
            roomBooking(answering(200, body));
            assertCannotBeLoaded(today(session));
        }
    }
}
