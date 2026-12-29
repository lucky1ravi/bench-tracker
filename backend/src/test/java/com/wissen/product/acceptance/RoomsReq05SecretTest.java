package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.wissen.product.account.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

@ExtendWith(OutputCaptureExtension.class)
class RoomsReq05SecretTest extends RoomsLinked {

    private String everythingSentToTheBrowser(MockHttpSession session) throws Exception {
        MockHttpServletResponse response = api.perform(get(CALL).session(session)).andReturn()
                .getResponse();
        StringBuilder all = new StringBuilder(response.getContentAsString());
        for (String name : response.getHeaderNames()) {
            all.append('\n').append(name).append(": ").append(response.getHeaders(name));
        }
        return response.getStatus() + "\n" + all;
    }

    @Test
    void req_5_a_nothing_sent_to_the_browser_holds_the_key() throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        assertThat(everythingSentToTheBrowser(session)).startsWith("200").doesNotContain(KEY);

        // Room Booking's own error text repeats the key: it must not travel on.
        roomBooking(answering(500, "{\"detail\":\"Bearer " + KEY + "\"}"));
        assertThat(everythingSentToTheBrowser(session)).doesNotContain(KEY);
    }

    @Test
    void req_5_b_no_log_holds_the_key_after_an_accepted_a_refused_and_a_failed_call(
            CapturedOutput output) throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        assertThat(today(session).status()).isEqualTo(200);
        roomBooking(answering(401, "Bearer " + KEY));
        today(session);
        roomBooking(answering(500, "Bearer " + KEY));
        today(session);

        assertThat(output.getAll()).doesNotContain(KEY);
    }
}
