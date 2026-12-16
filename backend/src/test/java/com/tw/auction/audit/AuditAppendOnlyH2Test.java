package com.tw.auction.audit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AuditAppendOnlyH2Test {
    @Autowired DataSource source;

    // Fast regression only. The acceptance evidence comes from the MySQL runtime account.
    @Test
    void test_only_append_allowed_when_runtime_permissions_are_restricted() throws SQLException {
        String password = UUID.randomUUID().toString();
        try (var admin = source.getConnection(); var ddl = admin.createStatement()) {
            ddl.execute("CREATE USER audit_reader PASSWORD '" + password + "'");
            try {
                ddl.execute("GRANT SELECT, INSERT ON audit.audit_record TO audit_reader");
                try (var app = DriverManager.getConnection(admin.getMetaData().getURL(), "audit_reader", password);
                     var probe = app.createStatement()) {
                    String copy = "INSERT INTO audit.audit_record SELECT * FROM audit.audit_record WHERE 1=0";
                    assertEquals(0, probe.executeUpdate(copy));
                    for (String sql : List.of("UPDATE audit.audit_record SET operator_name='x' WHERE 1=0",
                            "DELETE FROM audit.audit_record WHERE 1=0")) {
                        assertEquals(90096, assertThrows(SQLException.class, () -> probe.executeUpdate(sql)).getErrorCode());
                    }
                }
            } finally {
                ddl.execute("DROP USER audit_reader");
            }
        }
    }
}
