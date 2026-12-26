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

class Req21EntriesTest extends Acceptance {

    @Test
    void req_21_a_a_role_change_holds_who_whom_old_new_and_time() throws Exception {
        SignedInUser admin = company("Entry");
        assertThat(change(admin, admin.id(), Map.of("name", "Ada Admin")).ok()).isTrue();
        Answer added = add(admin, "Ravi Kumar", newEmail(), "RECRUITER", TEMPORARY);
        UUID id = UUID.fromString(JsonPath.read(added.body(), "$.id"));
        assertThat(change(admin, id, Map.of("role", "DELIVERY_MANAGER")).ok()).isTrue();
        Entry entry = log(admin).getFirst();
        assertThat(entry.who()).contains("Ada Admin");
        assertThat(entry.record()).contains("Ravi Kumar");
        assertThat(entry.kind()).isEqualToIgnoringCase("User");
        assertThat(entry.field()).containsIgnoringCase("role");
        assertThat(entry.oldValue()).containsIgnoringCase("recruiter");
        assertThat(entry.newValue().replace('_', ' ')).containsIgnoringCase("delivery manager");
        assertThat(entry.time()).matches("\\d{4}-\\d{2}-\\d{2}.*(Z|UTC)");
    }

    @Test
    void req_21_b_account_events_are_logged() throws Exception {
        SignedInUser admin = company("Events");
        SignedInUser user = staff(admin);
        signUp(user);
        assertThat(action(admin, user.id(), "reset-authenticator").ok()).isTrue();
        assertThat(temporaryPassword(admin, user.id(), TEMPORARY).ok()).isTrue();
        assertThat(action(admin, user.id(), "deactivate").ok()).isTrue();
        assertThat(action(admin, user.id(), "reactivate").ok()).isTrue();
        List<String> fields = log(admin).stream()
                .map(e -> e.field().toLowerCase(Locale.ROOT)).toList().reversed();
        // Replaced password, authenticator setup, reset, temporary password, off, on.
        assertThat(fields).hasSize(6);
        assertThat(fields.get(0)).contains("password");
        assertThat(fields.get(1)).contains("authenticator");
        assertThat(fields.get(2)).contains("reset");
        assertThat(fields.get(3)).contains("password");
        assertThat(fields.get(4)).contains("status");
        assertThat(fields.get(5)).contains("status");
    }

    @Test
    void req_21_c_sign_ins_failed_tries_downloads_and_empty_saves_add_nothing() throws Exception {
        SignedInUser admin = company("Quiet");
        SignedInUser user = staff(admin);
        Person person = signUp(user);
        int before = log(admin).size();
        signInAgain(user, person);
        password(new MockHttpSession(), person.email(), "a wrong password");
        csv(admin, "/api/team/csv", Map.of());
        Map<String, Object> now = listed(admin, user.id());
        assertThat(change(admin, user.id(), Map.of("name", (String) now.get("name"),
                "email", (String) now.get("email"))).ok()).isTrue();
        assertThat(log(admin)).hasSize(before);
    }

    @Test
    void req_21_d_an_edit_that_cannot_be_logged_is_not_made() throws Exception {
        SignedInUser admin = company("Broken log");
        SignedInUser user = staff(admin);
        assertThat(change(admin, user.id(), Map.of("name", "Before")).ok()).isTrue();
        String name = "refuse_" + admin.companyId().toString().replace("-", "");
        asOwner("CREATE FUNCTION " + name + "() RETURNS trigger LANGUAGE plpgsql AS "
                + "$$ BEGIN RAISE EXCEPTION 'no log'; END $$");
        asOwner("CREATE TRIGGER " + name + " BEFORE INSERT ON history FOR EACH ROW WHEN "
                + "(NEW.company_id = '" + admin.companyId() + "') EXECUTE FUNCTION " + name + "()");
        try {
            boolean told;
            try {
                told = !change(admin, user.id(), Map.of("name", "After")).ok();
            } catch (Exception failed) {
                told = true;
            }
            assertThat(told).isTrue();
            assertThat(listed(admin, user.id())).containsEntry("name", "Before");
        } finally {
            asOwner("DROP TRIGGER " + name + " ON history");
            asOwner("DROP FUNCTION " + name + "()");
        }
    }
}
