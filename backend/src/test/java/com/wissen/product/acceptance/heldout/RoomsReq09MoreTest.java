package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.acceptance.RoomsLinked;
import org.junit.jupiter.api.Test;

class RoomsReq09MoreTest extends RoomsLinked {

    private static String one(String room, String start, String title, String bookedBy) {
        return "{\"room\":\"" + room + "\",\"start\":\"" + start + "\",\"end\":\"23:00\",\"title\":\""
                + title + "\",\"bookedBy\":\"" + bookedBy + "\"}";
    }

    @Test
    void req_9_e_the_order_is_kept_as_given_and_unknown_fields_are_left_out() throws Exception {
        String long100 = "t".repeat(100);
        roomBooking(answering(200, "{\"date\":\"x\",\"bookings\":["
                + one("zebra", "10:00", "<b onclick=x()>Demo</b>", "Ravi") + ","
                + one("Neem", "10:00", long100, "Asha").replace("}", ",\"email\":\"a@example.com\"}")
                + "," + one("Neem", "09:00", "Earlier", "Asha") + "]}"));

        Answer answer = today(signedIn(Role.RECRUITER));

        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
        assertThat(bookings(answer.body())).extracting(b -> b.get("title"))
                .containsExactly("<b onclick=x()>Demo</b>", long100, "Earlier");
        assertThat(bookings(answer.body())).allSatisfy(b -> assertThat(b)
                .containsOnlyKeys("room", "start", "end", "title", "bookedBy"));
        assertThat(answer.body()).doesNotContain("a@example.com");
    }
}
