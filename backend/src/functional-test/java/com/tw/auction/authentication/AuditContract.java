package com.tw.auction.authentication;

import com.tw.auction.audit.AuditTrail;
import com.tw.auction.authentication.account.UserAccount;
import com.tw.auction.foundation.BusinessRule;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.tw.auction.audit.AuditTrail.Action.TEST_EVENT_CREATE;
import static com.tw.auction.audit.AuditTrail.ObjectType.TEST_EVENT;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.*;

abstract class AuditContract extends FoundationFixture {
    static final String PATH = "/api/audit-records";
    static final String TABLE = "audit.audit_record";
    @Autowired AuditTrail audit;
    @Autowired TransactionTemplate transaction;

    @AfterEach
    void clearIdentity() {
        SecurityContextHolder.clearContext();
    }

    private UserAccount actor() {
        return userAccountRepository.findByEmail("accountant@x.com").orElseThrow();
    }

    private void authenticate(String id) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(id, null, List.of()));
    }

    @Test
    void test_no_audit_when_no_transaction() {
        UserAccount actor = actor();
        authenticate(actor.getId());
        int count = rowCount(TABLE);

        assertThrows(IllegalTransactionStateException.class,
                () -> audit.record(actor, NOW, TEST_EVENT_CREATE, TEST_EVENT, newId()));
        assertEquals(count, rowCount(TABLE));
    }

    @Test
    void test_no_audit_when_unauthenticated() {
        assertDenied();
    }

    @Test
    void test_no_audit_when_operator_does_not_match() {
        authenticate(newId());
        assertDenied();
    }

    private void assertDenied() {
        UserAccount actor = actor();
        int count = rowCount(TABLE);

        assertThrows(BusinessRule.class, () -> transaction.executeWithoutResult(status ->
                audit.record(actor, NOW, TEST_EVENT_CREATE, TEST_EVENT, newId())));
        assertEquals(count, rowCount(TABLE));
    }

    @Test
    void test_no_audit_when_caller_rolls_back() {
        UserAccount actor = actor();
        authenticate(actor.getId());
        int count = rowCount(TABLE);

        transaction.executeWithoutResult(status -> {
            audit.record(actor, NOW, TEST_EVENT_CREATE, TEST_EVENT, newId());
            status.setRollbackOnly();
        });

        assertEquals(count, rowCount(TABLE));
    }

    @Test
    void test_no_business_change_when_audit_insert_fails() {
        UserAccount actor = actor();
        authenticate(actor.getId());
        int count = rowCount(TABLE);

        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                transaction.executeWithoutResult(status -> {
                    jdbcTemplate.update("UPDATE company_profile SET company_name='Changed' WHERE id=1");
                    audit.record(actor, NOW, TEST_EVENT_CREATE, TEST_EVENT, "x".repeat(256));
                }));

        assertEquals("Test", jdbcTemplate.queryForObject("SELECT company_name FROM company_profile WHERE id=1", String.class));
        assertEquals(count, rowCount(TABLE));
    }

    @Test
    void test_history_is_private_when_requester_is_not_chief() {
        for (String cookie : List.of(cfo, accountant, admin)) {
            api(cookie).get(PATH).then().statusCode(403).body("error_code", equalTo("access_denied"));
        }
        given().get(PATH).then().statusCode(401).body("error_code", equalTo("unauthenticated"));
    }

    @Test
    void test_bad_request_when_page_parameters_invalid() {
        for (String query : List.of("limit=0", "limit=201", "limit=abc", "after=-1")) {
            api(chief).get(PATH + "?" + query).then().statusCode(400).body("error_code", equalTo("invalid_parameter"));
        }
    }

    @Test
    void test_readonly_when_any_role_submits_mutation() {
        for (int i=0; i<3; i++) create().then().statusCode(200);
        String sql = "SELECT * FROM audit.audit_record ORDER BY id";
        var snapshot = jdbcTemplate.queryForList(sql);
        Object id = snapshot.get(snapshot.size()-1).get("id");

        for (String cookie : List.of(chief, accountant, cfo, admin, "")) {
            for (String path : List.of(PATH, PATH + "/" + id, "/api/audit", "/api/audit-trail")) {
                for (String verb : List.of("POST", "PUT", "PATCH", "DELETE")) {
                    var request = given().contentType(ContentType.JSON).body(Map.of("action", "custom"));
                    if (!cookie.isEmpty()) request.cookie(SESSION_COOKIE_NAME, cookie);
                    int response = request.request(verb, path).statusCode();
                    assertTrue(response >= 400 && response < 500, () -> verb + path + " returned " + response);
                }
            }
        }

        assertEquals(snapshot, jdbcTemplate.queryForList(sql));
    }

    @Test
    void test_newest_first_without_duplicates_when_new_rows_arrive_between_pages() {
        UserAccount actor = actor();
        authenticate(actor.getId());
        Instant time = Instant.parse("2026-12-31T17:30:00.123456Z");
        var start = jdbcTemplate.queryForObject("SELECT MAX(occurred_at) FROM audit.audit_record", java.sql.Timestamp.class);
        if (start != null && !start.toInstant().isBefore(time)) time = start.toInstant().plusSeconds(10);
        final Instant latest = time;
        transaction.executeWithoutResult(status -> {
            for (int i=0; i<120; i++) {
                audit.record(actor, latest.minusSeconds(i % 2), TEST_EVENT_CREATE, TEST_EVENT, newId());
            }
        });
        String sql = "SELECT id FROM audit.audit_record ORDER BY occurred_at DESC,id DESC LIMIT 120";
        List<Long> expected = jdbcTemplate.queryForList(sql, Long.class);

        String cursor = "";
        List<Long> actual = new ArrayList<>();
        for (int size : List.of(50, 50, 20)) {
            var page = api(chief).get(PATH + "?limit=" + size + cursor).then().statusCode(200).extract().jsonPath();
            actual.addAll(page.getList("items.id", Long.class));
            cursor = "&after=" + page.getString("nextAfter");
            if (actual.size() == 50) {
                transaction.executeWithoutResult(status ->
                        audit.record(actor, latest.plusSeconds(1), TEST_EVENT_CREATE, TEST_EVENT, newId()));
            }
        }

        assertEquals(expected, actual);
    }

    @Test
    void test_display_date_rolls_over_when_hanoi_crosses_new_year() {
        UserAccount actor = actor();
        authenticate(actor.getId());
        Instant instant = Instant.parse("2026-12-31T17:30:00.123456Z");
        transaction.executeWithoutResult(status ->
                audit.record(actor, instant, TEST_EVENT_CREATE, TEST_EVENT, "year-end"));
        Long id = jdbcTemplate.queryForObject("SELECT MAX(id) FROM audit.audit_record", Long.class);
        Long prior = jdbcTemplate.queryForList("SELECT id FROM audit.audit_record WHERE occurred_at>? ORDER BY occurred_at,id LIMIT 1",
                Long.class, java.sql.Timestamp.from(instant)).stream().findFirst().orElse(null);

        var response = api(chief).get(PATH + (prior == null ? "" : "?after=" + prior)).then().statusCode(200)
                .extract().jsonPath();
        Map<String, Object> entry = response.getMap("items.find { it.id == " + id + " }");

        assertEquals("01/01/2027 00:30", entry.get("occurredAtText"));
        assertEquals("2026-12-31T17:30:00Z", entry.get("occurredAt"));
        assertEquals("Sự kiện kiểm thử year-end", entry.get("objectText"));
    }

    @Test
    void test_first_audit_is_preserved_when_voucher_is_posted() {
        String number = create().then().statusCode(200).extract().path("number");
        String sql = "SELECT * FROM audit.audit_record WHERE object_id=? ORDER BY id";
        var original = jdbcTemplate.queryForMap(sql, number);

        api(accountant).post("/api/vouchers/" + number + "/post").then().statusCode(200);

        var entries = jdbcTemplate.queryForList(sql, number);
        assertEquals(2, entries.size());
        assertEquals(original, entries.get(0));
        assertEquals("voucher_create", entries.get(0).get("action"));
        assertEquals("voucher_post", entries.get(1).get("action"));
    }
}
