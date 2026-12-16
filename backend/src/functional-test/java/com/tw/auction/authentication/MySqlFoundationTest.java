package com.tw.auction.authentication;

import io.restassured.response.Response;
import com.tw.auction.audit.AuditPrivileges;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseProperties;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Supplier;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.*;

@Tag("mysql")
class MySqlFoundationTest extends FoundationFixture {
    @Autowired LiquibaseProperties migration;

    @Test
    void test_startup_refused_when_runtime_account_can_modify_audit() {
        var source = new DriverManagerDataSource(migration.getUrl(), migration.getUser(), migration.getPassword());

        var failure = assertThrows(IllegalStateException.class, new AuditPrivileges(source)::afterSingletonsInstantiated);

        assertTrue(failure.getMessage().contains("Restrict audit.*"));
    }

    @Test
    void test_update_is_rejected_when_connected_as_runtime_account() throws SQLException {
        assertForbidden("UPDATE audit.audit_record SET operator_name='x' WHERE id=?");
    }

    @Test
    void test_delete_is_rejected_when_connected_as_runtime_account() throws SQLException {
        assertForbidden("DELETE FROM audit.audit_record WHERE id=?");
    }

    private void assertForbidden(String statement) throws SQLException {
        create().then().statusCode(200);
        var owner = new org.springframework.jdbc.core.JdbcTemplate(
                new DriverManagerDataSource(migration.getUrl(), migration.getUser(), migration.getPassword()));
        var original = owner.queryForMap("SELECT * FROM audit.audit_record ORDER BY id DESC LIMIT 1");
        try (var connection = jdbcTemplate.getDataSource().getConnection();
             var sql = connection.prepareStatement(statement)) {
            sql.setObject(1, original.get("id"));
            SQLException denied = assertThrows(SQLException.class, sql::executeUpdate);
            assertEquals(1142, denied.getErrorCode());
            assertEquals("42000", denied.getSQLState());
        }
        assertEquals(original, owner.queryForMap("SELECT * FROM audit.audit_record WHERE id=?", original.get("id")));
    }

    @Test
    void test_audit_is_append_only_when_using_runtime_account() throws SQLException {
        create().then().statusCode(200);
        String query = "SELECT * FROM audit.audit_record ORDER BY id DESC LIMIT 1";
        Map<String, Object> original = jdbcTemplate.queryForMap(query);
        DataSource source = jdbcTemplate.getDataSource();
        assertNotNull(source);
        try (var connection = source.getConnection(); var sql = connection.createStatement()) {
            assertEquals("MySQL", connection.getMetaData().getDatabaseProductName());
            for (String action : List.of("DELETE FROM audit.audit_record", "UPDATE audit.audit_record SET operator_name='x'")) {
                SQLException denied = assertThrows(SQLException.class,
                        () -> sql.executeUpdate(action + " WHERE id=" + original.get("id")));
                assertEquals(1142, denied.getErrorCode());
                assertEquals("42000", denied.getSQLState());
            }
        }
        assertEquals(original, jdbcTemplate.queryForMap(query));
    }

    @Test
    void test_period_writes_are_serialized_when_close_races_with_create() throws Exception {
        List<Integer> results = race(this::create, () -> close(chief));
        String state = jdbcTemplate.queryForObject("SELECT period_status FROM accounting_period WHERE id=202601", String.class);

        assertEquals(List.of(200, 400), results);
        assertEquals("Open".equals(state) ? 1 : 0, rowCount("voucher"));
    }

    @Test
    void test_only_one_close_succeeds_when_two_users_confirm() throws Exception {
        int count = rowCount("audit.audit_record");

        List<Integer> results = race(() -> close(chief), () -> close(cfo));

        assertEquals(List.of(200, 400), results);
        assertEquals(count + 1, rowCount("audit.audit_record"));
    }

    private static List<Integer> race(Supplier<Response> left, Supplier<Response> right) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> a = pool.submit(() -> { start.await(10, TimeUnit.SECONDS); return left.get().statusCode(); });
            Future<Integer> b = pool.submit(() -> { start.await(10, TimeUnit.SECONDS); return right.get().statusCode(); });
            int first = a.get(30, TimeUnit.SECONDS);
            int second = b.get(30, TimeUnit.SECONDS);
            return List.of(Math.min(first, second), Math.max(first, second));
        } finally {
            pool.shutdownNow();
        }
    }
}
