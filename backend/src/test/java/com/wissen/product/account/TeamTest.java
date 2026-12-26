package com.wissen.product.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wissen.product.auth.SignedInUser;
import com.wissen.product.support.ApiTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class TeamTest extends ApiTest {

    private ResultActions add(SignedInUser admin, String email) throws Exception {
        String body = """
                {"email":"%s","name":"Asha","role":"RECRUITER","temporaryPassword":"temporary-words-1"}
                """.formatted(email);
        return api.perform(post("/api/team").with(as(admin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void anAdminAddsAPersonAndItIsRecorded() throws Exception {
        SignedInUser admin = company("Team");
        String email = "asha-" + UUID.randomUUID() + "@example.com";
        add(admin, email).andExpect(status().isCreated());
        add(admin, email).andExpect(status().isConflict());
        api.perform(get("/api/team").with(as(admin))).andExpect(jsonPath("$.length()").value(2));
        api.perform(get("/api/history").with(as(admin)))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entries[0].newValue").value("Added as Recruiter"));
    }

    @Test
    void noCallGivesTheStartersMemberRoleOrTheNameOfTheApp() throws Exception {
        SignedInUser admin = company("Refused");
        for (String[] wrong : new String[][] {{"Asha", "MEMBER"}, {" system ", "RECRUITER"}}) {
            String body = """
                    {"email":"a-%s@example.com","name":"%s","role":"%s","temporaryPassword":"temporary-words-1"}
                    """.formatted(UUID.randomUUID(), wrong[0], wrong[1]);
            api.perform(post("/api/team").with(as(admin)).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        api.perform(get("/api/team").with(as(admin))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void spacesAndCapitalsAreNotPartOfANewAddressOrName() throws Exception {
        SignedInUser admin = company("Spaces");
        String email = "asha-" + UUID.randomUUID() + "@example.com";
        add(admin, "  " + email.toUpperCase(java.util.Locale.ROOT) + " ").andExpect(status().isCreated());
        api.perform(get("/api/team").with(as(admin)))
                .andExpect(jsonPath("$[?(@.name == 'Asha')].email").value(email));
    }

    @Test
    void refusedInputSaysWhatToCorrectWithoutRepeatingIt() throws Exception {
        SignedInUser admin = company("Messages");
        String[][] wrong = {
            {"   ", "a@example.com", "Enter a name."},
            {"Asha", "a..b@example.com", "Enter a work email address, such as name@example.com."},
            {"", "", "Enter a name."}};
        for (String[] input : wrong) {
            String body = """
                    {"name":"%s","email":"%s","role":"RECRUITER","temporaryPassword":"temporary-words-1"}
                    """.formatted(input[0], input[1]);
            api.perform(post("/api/team").with(as(admin)).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value(input[2]));
        }
    }

    @Test
    void aMemberCannotManagePeopleOrReadTheHistory() throws Exception {
        SignedInUser member = user(company("Members").companyId(), Role.MEMBER);
        api.perform(get("/api/team").with(as(member))).andExpect(status().isForbidden());
        api.perform(get("/api/history").with(as(member))).andExpect(status().isForbidden());
        api.perform(get("/api/me").with(as(member))).andExpect(status().isOk());
    }

    private ResultActions temporaryPassword(SignedInUser admin, UUID user, String temporary)
            throws Exception {
        return api.perform(post("/api/team/" + user + "/temporary-password").with(as(admin))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"temporaryPassword\":\"" + temporary + "\"}"));
    }

    private ResultActions resetAuthenticator(SignedInUser admin, UUID user) throws Exception {
        return api.perform(post("/api/team/" + user + "/reset-authenticator").with(as(admin))
                .with(csrf()));
    }

    @Test
    void aTemporaryPasswordEndsTheSessionAndMustBeReplaced() throws Exception {
        SignedInUser admin = company("Reset");
        SignedInUser member = user(admin.companyId(), Role.MEMBER);
        api.perform(get("/api/me").with(as(member))).andExpect(status().isOk());
        temporaryPassword(admin, member.id(), "short").andExpect(status().isBadRequest());
        temporaryPassword(admin, member.id(), "temporary-words-2").andExpect(status().isNoContent());

        api.perform(get("/api/me").with(as(member))).andExpect(status().isUnauthorized());
        Account after = scope.call(admin.companyId(), () -> accounts.byId(member.id()).orElseThrow());
        assertThat(after.mustChangePassword()).isTrue();
        assertThat(passwords.matches("temporary-words-2", after.passwordHash())).isTrue();
        api.perform(get("/api/history").with(as(admin)))
                .andExpect(jsonPath("$.entries[0].field").value("Password"))
                .andExpect(jsonPath("$.entries[0].newValue").value("Password changed"));
    }

    @Test
    void resettingWithNoAuthenticatorChangesNothing() throws Exception {
        SignedInUser admin = company("None set up");
        SignedInUser member = user(admin.companyId(), Role.MEMBER);
        resetAuthenticator(admin, member.id()).andExpect(status().isNoContent());

        api.perform(get("/api/me").with(as(member))).andExpect(status().isOk());
        api.perform(get("/api/history").with(as(admin))).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void theListSaysWhoHasAnAuthenticatorAndAResetRemovesItOnly() throws Exception {
        SignedInUser admin = company("Phone");
        SignedInUser member = user(admin.companyId(), Role.MEMBER);
        scope.run(admin.companyId(), () -> {
            accounts.setSecondFactorSecret(member.id(), "locked secret");
            accounts.acceptSecondFactor(member.id(), 1);
        });
        String listed = "$[?(@.id == '" + member.id() + "')].authenticatorSetUp";
        api.perform(get("/api/team").with(as(admin))).andExpect(jsonPath(listed).value(true));
        Account before = scope.call(admin.companyId(), () -> accounts.byId(member.id()).orElseThrow());

        resetAuthenticator(admin, member.id()).andExpect(status().isNoContent());

        api.perform(get("/api/team").with(as(admin))).andExpect(jsonPath(listed).value(false));
        Account after = scope.call(admin.companyId(), () -> accounts.byId(member.id()).orElseThrow());
        assertThat(after.passwordHash()).isEqualTo(before.passwordHash());
        assertThat(after.mustChangePassword()).isEqualTo(before.mustChangePassword());
        assertThat(after.secondFactorSecret()).isNull();
    }

    @Test
    void nobodyResetsTheirOwnSignInAndAMemberResetsNobody() throws Exception {
        SignedInUser admin = company("Own");
        SignedInUser member = user(admin.companyId(), Role.MEMBER);
        temporaryPassword(admin, admin.id(), "temporary-words-3").andExpect(status().isConflict());
        resetAuthenticator(admin, admin.id()).andExpect(status().isConflict());
        temporaryPassword(member, admin.id(), "temporary-words-3").andExpect(status().isForbidden());
        resetAuthenticator(member, admin.id()).andExpect(status().isForbidden());
    }

    @Test
    void aSwitchedOffPersonIsOutAtOnce() throws Exception {
        SignedInUser admin = company("Off");
        SignedInUser member = user(admin.companyId(), Role.MEMBER);
        api.perform(post("/api/team/" + member.id() + "/deactivate").with(as(admin)).with(csrf()))
                .andExpect(status().isNoContent());
        api.perform(get("/api/me").with(as(member))).andExpect(status().isUnauthorized());
        api.perform(post("/api/team/" + admin.id() + "/deactivate").with(as(admin)).with(csrf()))
                .andExpect(status().isConflict());
    }
}
