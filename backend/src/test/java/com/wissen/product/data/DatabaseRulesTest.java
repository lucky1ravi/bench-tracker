package com.wissen.product.data;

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
        "TRUNCATE history"
    })
    void theAppCannotRemoveUsersOrAlterHistory(String command) throws SQLException {
        String address = "jdbc:postgresql://localhost:" + databasePort() + "/postgres";
        try (Connection app = DriverManager.getConnection(address, "app", "only-for-tests");
                Statement ask = app.createStatement()) {
            assertThatThrownBy(() -> ask.execute(command))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("permission denied");
        }
    }
}
