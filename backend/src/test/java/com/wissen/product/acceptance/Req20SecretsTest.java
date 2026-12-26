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
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class Req20SecretsTest extends Acceptance {

    @Test
    void req_20_b_no_password_or_hash_is_in_answers_log_files_or_program_log(
            org.springframework.boot.test.system.CapturedOutput output) throws Exception {
        SignedInUser admin = company("Secret");
        String email = newEmail();
        List<String> answers = new ArrayList<>();
        Answer added = add(admin, "Asha", email, "RECRUITER", "first-secret-words");
        assertThat(added.status()).isEqualTo(201);
        UUID id = UUID.fromString(JsonPath.read(added.body(), "$.id"));
        answers.add(added.body());
        answers.add(temporaryPassword(admin, id, "second-secret-words").body());
        answers.add(temporaryPassword(admin, id, "tooshortpw1").body());
        MockHttpSession session = accepted(email, "second-secret-words", "NEW_PASSWORD");
        answers.add(newPassword(session, "third-secret-words").body());
        answers.add(download(admin, "/api/team", Map.of()).body());
        for (String path : List.of("/api/team/csv", "/api/history", "/api/history/csv")) {
            Answer answer = download(admin, path, Map.of());
            assertThat(answer.status()).as(path).isEqualTo(200);
            answers.add(answer.body());
        }
        answers.add(output.getAll());
        for (String text : answers) {
            assertThat(text).doesNotContain("first-secret-words", "second-secret-words",
                    "third-secret-words", "tooshortpw1", "$2a$", "$2b$", "{pbkdf2");
        }
    }

    @Test
    void req_20_c_setup_shows_and_stores_no_supplied_password() throws Exception {
        SetupRun run = SetupRun.fresh(databasePort());
        Map<String, String> supplied = run.complete();
        String stored = run.users().toString();
        for (String password : supplied.values()) {
            assertThat(run.allOutput()).doesNotContain(password);
            assertThat(stored).doesNotContain(password);
        }
    }
}
