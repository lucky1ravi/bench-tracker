package com.wissen.product.data;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.wissen.product.support.ApiTest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** What the database refuses to the app's own login, whatever the code asks for. */
class DatabaseRulesTest extends ApiTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "DELETE FROM users",
        "TRUNCATE users CASCADE",
        "UPDATE history SET new_value = 'other'",
        "DELETE FROM history",
        "TRUNCATE history",
        "DELETE FROM skills",
        "TRUNCATE skills CASCADE",
        "DELETE FROM positions",
        "TRUNCATE positions CASCADE",
        "TRUNCATE position_skills"
    })
    void theAppCannotRemoveRecordsOrAlterHistory(String command) throws SQLException {
        try (Connection app = appLogin(); Statement ask = app.createStatement()) {
            assertThatThrownBy(() -> ask.execute(command))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("permission denied");
        }
    }

    @Test
    void theAppCanTakeASkillOffAPosition() throws SQLException {
        try (Connection app = appLogin(); Statement ask = app.createStatement()) {
            assertThatCode(() -> ask.execute("DELETE FROM position_skills"))
                    .doesNotThrowAnyException();
        }
    }

    private static Connection appLogin() throws SQLException {
        String address = "jdbc:postgresql://localhost:" + databasePort() + "/postgres";
        return DriverManager.getConnection(address, "app", "only-for-tests");
    }
}
