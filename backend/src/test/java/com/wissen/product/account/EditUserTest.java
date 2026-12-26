package com.wissen.product.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wissen.product.auth.SignedInUser;
import com.wissen.product.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class EditUserTest extends ApiTest {

    private void change(SignedInUser admin, SignedInUser user, String body, int expected)
            throws Exception {
        api.perform(patch("/api/team/" + user.id()).with(as(admin)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expected));
    }

    private Account account(SignedInUser user) {
        return scope.call(user.companyId(), () -> accounts.byId(user.id()).orElseThrow());
    }

    @Test
    void onlyARoleOrEmailChangeEndsSignInsAndItStaysSo() throws Exception {
        SignedInUser admin = company("Resets");
        SignedInUser user = user(admin.companyId(), Role.RECRUITER);
        change(admin, user, "{\"name\":\"Another Name\"}", 204);
        assertThat(account(user).signInResets()).isZero();
        change(admin, user, "{\"role\":\"DELIVERY_MANAGER\"}", 204);
        change(admin, user, "{\"role\":\"RECRUITER\"}", 204);
        assertThat(account(user).signInResets()).isEqualTo(2);
    }

    @Test
    void withAnotherAdminLeftNobodyDeactivatesThemselves() throws Exception {
        SignedInUser admin = company("Self");
        user(admin.companyId(), Role.ADMIN);
        api.perform(post("/api/team/" + admin.id() + "/deactivate").with(as(admin)).with(csrf()))
                .andExpect(status().isBadRequest());
        assertThat(account(admin).active()).isTrue();
    }

    @Test
    void wrongValuesChangeNothing() throws Exception {
        SignedInUser admin = company("Wrong values");
        SignedInUser user = user(admin.companyId(), Role.RECRUITER);
        Account before = account(user);
        for (String body : new String[] {"{\"name\":\"  \"}", "{\"email\":\"\"}",
                "{\"email\":\"no-address\"}", "{\"name\":\"system\"}", "{\"role\":\"MEMBER\"}"}) {
            change(admin, user, body, 400);
        }
        assertThat(account(user)).isEqualTo(before);
    }
}
