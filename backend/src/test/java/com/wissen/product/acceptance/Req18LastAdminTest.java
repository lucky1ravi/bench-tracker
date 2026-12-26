package com.wissen.product.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.jayway.jsonpath.JsonPath;
import com.wissen.product.auth.SignedInUser;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class Req18LastAdminTest extends Acceptance {

    @Test
    void req_18_a_the_only_admin_cannot_be_deactivated_or_given_another_role() throws Exception {
        SignedInUser admin = company("Only");
        Answer off = action(admin, admin.id(), "deactivate");
        Answer role = change(admin, admin.id(), Map.of("role", "RECRUITER"));
        assertThat(off.status()).isEqualTo(409);
        assertThat(role.status()).isEqualTo(409);
        assertThat(off.body()).contains("LAST_ADMIN");
        assertThat(listed(admin, admin.id())).containsEntry("role", "ADMIN")
                .containsEntry("active", true);
    }

    private long activeAdmins(SignedInUser any) {
        return scope.call(any.companyId(), () -> accounts.all().stream()
                .filter(a -> a.active() && a.role().name().equals("ADMIN"))
                .count());
    }

    @Test
    void req_18_b_two_admins_deactivating_each_other_leave_one() throws Exception {
        for (int round = 0; round < 10; round++) {
            SignedInUser first = company("Race " + round);
            SignedInUser second = user(first.companyId(), com.wissen.product.account.Role.ADMIN);
            var together = new java.util.concurrent.CyclicBarrier(2);
            try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
                var one = pool.submit(() -> {
                    together.await();
                    return action(first, second.id(), "deactivate").ok();
                });
                var two = pool.submit(() -> {
                    together.await();
                    return action(second, first.id(), "deactivate").ok();
                });
                assertThat(List.of(one.get(), two.get())).containsExactlyInAnyOrder(true, false);
            }
            assertThat(activeAdmins(first)).isEqualTo(1);
        }
    }

    @Test
    void req_18_c_a_deactivated_admin_does_not_count() throws Exception {
        SignedInUser admin = company("One left");
        SignedInUser other = user(admin.companyId(), com.wissen.product.account.Role.ADMIN);
        assertThat(action(admin, other.id(), "deactivate").ok()).isTrue();
        assertThat(action(admin, admin.id(), "deactivate").status()).isEqualTo(409);
        assertThat(listed(admin, admin.id())).containsEntry("active", true);
    }
}
