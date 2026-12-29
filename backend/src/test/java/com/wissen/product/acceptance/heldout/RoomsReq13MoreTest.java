package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.acceptance.RoomsLinked;
import java.io.IOException;
import java.io.OutputStream;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class RoomsReq13MoreTest extends RoomsLinked {

    @Test
    void req_13_c_a_redirect_is_not_followed() throws Exception {
        roomBooking(exchange -> {
            if (exchange.getRequestURI().getPath().equals("/elsewhere")) {
                answering(200, EXAMPLE).to(exchange);
            } else {
                exchange.getResponseHeaders().add("Location", "/elsewhere");
                exchange.sendResponseHeaders(302, -1);
            }
        });

        assertCannotBeLoaded(today(signedIn(Role.RECRUITER)));
        assertThat(RECEIVED).hasSize(1);
    }

    @Test
    void req_13_a_an_answer_that_trickles_past_5_seconds_is_given_up() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        roomBooking(exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream out = exchange.getResponseBody()) {
                // Each piece arrives soon after the last; all of it takes 14 seconds.
                for (int i = 0; i < 14; i++) {
                    out.write(' ');
                    out.flush();
                    Thread.sleep(1000);
                }
                out.write(EXAMPLE.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } catch (InterruptedException | IOException gone) {
                // The caller hung up, as it should.
            }
        });

        long start = System.nanoTime();
        Answer answer = today(session);

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(9));
        assertCannotBeLoaded(answer);
    }

    @Test
    void req_13_c_values_that_break_the_agreement_give_no_list() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        List<String> wrong = List.of(
                EXAMPLE.replace("\"Review\"", "null"),
                EXAMPLE.replace("\"Review\"", "7"),
                EXAMPLE.replace("\"10:00\", \"end\": \"11:00\"", "\"10 am\", \"end\": \"11:00\""));
        for (String body : wrong) {
            roomBooking(answering(200, body));
            assertCannotBeLoaded(today(session));
        }
        roomBooking(answering(201, EXAMPLE));
        assertCannotBeLoaded(today(session));
        roomBooking(exchange -> exchange.close());
        assertCannotBeLoaded(today(session));
    }
}
