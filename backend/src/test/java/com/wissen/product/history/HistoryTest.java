package com.wissen.product.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wissen.product.auth.SignedInUser;
import com.wissen.product.support.ApiTest;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class HistoryTest extends ApiTest {

    @Autowired
    private History history;

    private void deactivate(SignedInUser admin, UUID user) throws Exception {
        api.perform(post("/api/team/" + user + "/deactivate").with(as(admin)).with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void entriesComeFiftyToAPageAndUnchangedFieldsGetNone() throws Exception {
        SignedInUser admin = company("Pages");
        History.Subject subject = new History.Subject("Thing", UUID.randomUUID(), "A thing");
        scope.run(admin.companyId(), () -> {
            for (int i = 1; i <= 51; i++) {
                history.add(admin.companyId(), History.Who.SYSTEM, subject, "Number", null, "" + i);
            }
            history.add(admin.companyId(), History.Who.SYSTEM, subject, "Number", "51", "51");
        });
        api.perform(get("/api/history").with(as(admin)))
                .andExpect(jsonPath("$.total").value(51))
                .andExpect(jsonPath("$.pages").value(2))
                .andExpect(jsonPath("$.entries.length()").value(50))
                .andExpect(jsonPath("$.entries[0].newValue").value("51"));
        api.perform(get("/api/history?page=2").with(as(admin)))
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.entries[0].newValue").value("1"));
        api.perform(get("/api/history?page=0").with(as(admin))).andExpect(status().isBadRequest());
    }

    @Test
    void theEmailTellsTwoAdminsWithOneNameApartAndASecondDeactivationAddsNothing() throws Exception {
        SignedInUser first = company("Names");
        SignedInUser second = user(first.companyId(), first.role());
        SignedInUser one = user(first.companyId(), com.wissen.product.account.Role.RECRUITER);
        SignedInUser two = user(first.companyId(), com.wissen.product.account.Role.RECRUITER);
        deactivate(first, one.id());
        deactivate(second, two.id());
        deactivate(second, two.id());
        api.perform(get("/api/history").with(as(first)))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.entries[0].who").value("ADMIN (" + email(second) + ")"))
                .andExpect(jsonPath("$.entries[1].who").value("ADMIN (" + email(first) + ")"))
                .andExpect(jsonPath("$.entries[0].kind").value("User"))
                .andExpect(jsonPath("$.entries[0].record").value("RECRUITER"))
                .andExpect(jsonPath("$.entries[0].field").value("Status"))
                .andExpect(jsonPath("$.entries[0].oldValue").value("Active"))
                .andExpect(jsonPath("$.entries[0].newValue").value("Deactivated"));
    }

    @Test
    void aNewKindIsFoundByItsFilterAndItsFileRunsNoFormula() throws Exception {
        SignedInUser admin = company("Kinds");
        scope.run(admin.companyId(), () -> {
            history.add(admin.companyId(), History.Who.SYSTEM,
                    new History.Subject("Invoice", UUID.randomUUID(), "=1+1"), "Note",
                    null, "  @say \"hi\", Chloé");
            history.add(admin.companyId(), History.Who.SYSTEM,
                    new History.Subject("Thing", UUID.randomUUID(), "A thing"), "Note", null, "x");
        });
        api.perform(get("/api/history?kind=Invoice&who=system").with(as(admin)))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entries[0].record").value("=1+1"));
        String file = api.perform(get("/api/history/csv?kind=Invoice").with(as(admin)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(file).startsWith("\uFEFF\"Time (UTC)\",")
                .contains("\"Invoice\",\"'=1+1\",\"Note\",\"\",\"'  @say \"\"hi\"\", Chloé\"\r\n")
                .doesNotContain("Thing");
        for (String wrong : new String[] {"from=yesterday", "before=%2B999999-01-01T00:00:00Z",
            "from=2020-01-01T00:00:00Z&before=2020-01-01T00:00:00Z"}) {
            api.perform(get(URI.create("/api/history?" + wrong)).with(as(admin)))
                    .andExpect(jsonPath("$.code").value("DATES_WRONG"));
        }
    }

    @Test
    void aLockIsLoggedOnceAsTheSystemAndRefusedTriesAreNot() throws Exception {
        SignedInUser admin = company("Locks");
        SignedInUser person = user(admin.companyId(), com.wissen.product.account.Role.RECRUITER);
        String body = "{\"email\":\"" + email(person) + "\",\"password\":\"wrong password here\"}";
        for (int i = 0; i < 6; i++) {
            api.perform(post("/api/sign-in").with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized());
        }
        api.perform(get("/api/history").with(as(admin)))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entries[0].who").value("System"))
                .andExpect(jsonPath("$.entries[0].field").value("Account"))
                .andExpect(jsonPath("$.entries[0].oldValue").value("Open"))
                .andExpect(jsonPath("$.entries[0].newValue").value("Locked for 15 minutes"));
    }
}
