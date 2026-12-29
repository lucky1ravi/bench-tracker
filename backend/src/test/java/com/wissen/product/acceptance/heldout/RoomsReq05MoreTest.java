package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.acceptance.RoomsLinked;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpSession;

@ExtendWith(OutputCaptureExtension.class)
class RoomsReq05MoreTest extends RoomsLinked {

    @Test
    void req_5_b_no_log_holds_names_or_titles_of_an_unreadable_answer(CapturedOutput output)
            throws Exception {
        MockHttpSession session = signedIn(Role.RECRUITER);
        roomBooking(answering(200, "{\"bookings\":[{\"room\":\"Neem\",\"title\":Quokka-plan,"
                + "\"bookedBy\":\"Zebedee\"}]}"));
        assertCannotBeLoaded(today(session));

        assertThat(output.getAll()).doesNotContain("Quokka", "Zebedee", KEY);
    }
}
