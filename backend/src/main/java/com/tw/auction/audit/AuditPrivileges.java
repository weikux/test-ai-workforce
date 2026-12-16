package com.tw.auction.audit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

@Component
@Slf4j
@RequiredArgsConstructor
public class AuditPrivileges implements SmartInitializingSingleton {
    private final DataSource source;

    @Override
    public void afterSingletonsInstantiated() {
        try (Connection connection = source.getConnection()) {
            if (!"MySQL".equals(connection.getMetaData().getDatabaseProductName())) {
                log.info("Skipping MySQL audit verification on {}", connection.getMetaData().getDatabaseProductName());
                return;
            }
            try (Statement probe = connection.createStatement()) {
                probe.executeQuery("SELECT id FROM audit.audit_record WHERE 1=0").close();
                probe.executeUpdate("INSERT INTO audit.audit_record SELECT * FROM audit.audit_record WHERE 1=0");
                assertDenied(probe, "UPDATE audit.audit_record SET operator_name=operator_name WHERE 1=0");
                assertDenied(probe, "DELETE FROM audit.audit_record WHERE 1=0");
                log.info("Verified MySQL audit access for the runtime account");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Cannot verify MySQL audit permissions", ex);
        }
    }

    private static void assertDenied(Statement probe, String sql) throws SQLException {
        try {
            probe.executeUpdate(sql);
        } catch (SQLException denied) {
            if (denied.getErrorCode() == 1142 && "42000".equals(denied.getSQLState())) {
                return;
            }
            throw denied;
        }
        throw new IllegalStateException("Restrict audit.* to SELECT and INSERT for the runtime user. Allowed: " + sql);
    }
}
