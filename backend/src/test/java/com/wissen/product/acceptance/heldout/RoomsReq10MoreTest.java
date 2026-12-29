package com.wissen.product.acceptance.heldout;

import static org.assertj.core.api.Assertions.assertThat;

import com.wissen.product.account.Role;
import com.wissen.product.acceptance.RoomsLinked;
import com.wissen.product.auth.SignedInUser;
import org.junit.jupiter.api.Test;

class RoomsReq10MoreTest extends RoomsLinked {

    @Test
    void req_10_c_a_role_taken_away_in_the_database_stops_the_next_call() throws Exception {
        SignedInUser admin = company("Rooms");
        Member manager = member(admin, "DELIVERY_MANAGER");
        assertThat(today(manager.session()).status()).isEqualTo(200);
        // As on the other copy: the change never reaches this session.
        scope.run(admin.companyId(), () -> database
                .sql("UPDATE users SET role = 'MEMBER' WHERE id = :id")
                .param("id", manager.id())
                .update());
        RECEIVED.clear();

        Answer answer = today(manager.session());

        assertThat(answer.status()).isIn(401, 403);
        assertThat(answer.body()).doesNotContain("bookedBy", "Standup");
        assertThat(RECEIVED).isEmpty();
    }
}
