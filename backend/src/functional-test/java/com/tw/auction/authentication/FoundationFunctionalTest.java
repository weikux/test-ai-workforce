package com.tw.auction.authentication;

import com.tw.auction.authentication.session.SessionTokens;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.*;

class FoundationFunctionalTest extends FoundationFixture {
    private static final String EMAIL = "accountant@x.com";
    private static final String COMPANY = "/api/company";
    private static final String ACCOUNTS = "/api/accounts";
    private static final String VOUCHERS = "/api/vouchers";

    private String path(String email) {
        return ACCOUNTS + "/" + userAccountRepository.findByEmail(email).orElseThrow().getId();
    }

    private String reset() {
        return api(admin).post(path(EMAIL) + "/reset").then().statusCode(200).extract().path("token");
    }

    private Response setup(String token, String email, String password) {
        return given().contentType(ContentType.JSON).header("X-Forwarded-Proto", "https")
                .body(Map.of("email", email, "token", token, "password", password)).post("/api/auth/set-password");
    }

    @Test
    void test_only_admin_manages_users_when_roles_differ() {
        for (String cookie : List.of(chief, cfo, accountant)) {
            api(cookie).get(ACCOUNTS).then().statusCode(403);
            api(cookie).post(path(EMAIL) + "/reset").then().statusCode(403);
        }
        api(admin).get(ACCOUNTS).then().statusCode(200);
    }

    @Test
    void test_last_admin_remains_active_when_demotion_or_disabling_requested() {
        String account = path("admin@x.com");

        api(admin).body(Map.of("role", "CFO")).patch(account).then().statusCode(400);
        api(admin).body(Map.of("enabled", false)).patch(account).then().statusCode(400);

        api(admin).get(ACCOUNTS).then().statusCode(200);
    }

    @Test
    void test_normalized_address_is_unique_when_creating_accounts() {
        Map<String,String> account = Map.of("email", "NEW@x.com", "displayName", "New", "role", "ACCOUNTANT");
        String token = api(admin).body(account).post(ACCOUNTS).then().statusCode(200).extract().path("token");
        String password = "Aa7" + newId();

        api(admin).body(account).post(ACCOUNTS).then().statusCode(400);
        setup(token, "new@x.com", password).then().statusCode(204);

        login("new@x.com", password, false).then().statusCode(200);
    }

    @Test
    void test_all_sessions_stay_revoked_when_account_reenabled() {
        String account = path(EMAIL);
        String second = givenSession(userAccountRepository.findByEmail(EMAIL).orElseThrow().getId(), true);

        api(admin).body(Map.of("enabled", false)).patch(account).then().statusCode(204);
        api(admin).body(Map.of("enabled", true)).patch(account).then().statusCode(204);

        api(accountant).get(ME_PATH).then().statusCode(401);
        api(second).get(ME_PATH).then().statusCode(401);
        api(chief).get(ME_PATH).then().statusCode(200);
    }

    @Test
    void test_only_latest_reset_works_when_account_reissued() {
        String old = reset();
        String token = reset();
        String password = "Aa7" + newId();

        setup(old, EMAIL, password).then().statusCode(400);
        setup(token, "cfo@x.com", password).then().statusCode(400);
        setup(token, EMAIL, "a").then().statusCode(400);
        setup(token, EMAIL, password).then().statusCode(204);

        login(EMAIL, password, false).then().statusCode(200);
        api(accountant).get(ME_PATH).then().statusCode(401);
    }

    @Test
    void test_password_cannot_change_when_setup_expires() {
        String token = reset();
        advance(Duration.ofDays(1));

        setup(token, EMAIL, "Aa7" + newId()).then().statusCode(400);
    }

    @Test
    void test_only_one_setup_succeeds_when_requests_compete() {
        String token = reset();
        String password = "Aa7" + newId();

        var first = CompletableFuture.supplyAsync(() -> setup(token, EMAIL, password).statusCode());
        var second = CompletableFuture.supplyAsync(() -> setup(token, EMAIL, password).statusCode());

        assertEquals(java.util.Set.of(204, 400), new java.util.HashSet<>(List.of(first.join(), second.join())));
    }

    private Map<String,String> company() {
        return Map.of("name", "Công ty", "taxCode", "1234567890-001", "address", "Hà Nội", "fiscalYearStart", "01-01");
    }

    @Test
    void test_company_stays_unchanged_when_profile_validation_fails() {
        api(chief).body(company()).put(COMPANY).then().statusCode(200);
        Map<String, Object> original = api(chief).get(COMPANY).as(Map.class);

        for (var bad : Map.of("name", "   ", "address", " ", "fiscalYearStart", "01-02",
                "taxCode", "1234567890-000", "logo", "data:image/png;base64,Zm9v").entrySet()) {
            var profile = new HashMap<>(company());
            profile.put(bad.getKey(), bad.getValue());
            api(chief).body(profile).put(COMPANY).then().statusCode(400);
        }

        assertEquals(original, api(chief).get(COMPANY).as(Map.class));
    }

    @Test
    void test_company_permissions_when_four_roles_call_endpoint() {
        for (String cookie : List.of(admin, chief, cfo, accountant)) {
            api(cookie).get(COMPANY).then().statusCode(200);
            api(cookie).body(company()).put(COMPANY).then().statusCode(
                    cookie.equals(admin) || cookie.equals(chief) ? 200 : 403);
        }
    }

    @Test
    void test_fiscal_month_stays_fixed_when_year_exists() {
        var changed = new HashMap<>(company());
        changed.put("fiscalYearStart", "03-01");

        api(admin).body(changed).put(COMPANY).then().statusCode(400);

        api(admin).get(COMPANY).then().body("fiscalYearStart", equalTo("01-01"));
    }

    @Test
    void test_february_has_leap_day_when_year_is_2028() {
        api(chief).body(Map.of("year", 2028)).post("/api/fiscal-years").then().statusCode(200);

        api(accountant).get("/api/periods/by-date?date=2028-02-29").then().statusCode(200)
                .body("id", equalTo(202802), "endDate", equalTo("2028-02-29"));
    }

    @Test
    void test_ledger_unchanged_when_draft_unbalanced() {
        String number = api(accountant).body(voucher("2026-01-15", "99")).post(VOUCHERS)
                .then().statusCode(200).extract().path("number");

        api(accountant).post(VOUCHERS + "/" + number + "/post").then().statusCode(400);
        close(chief).then().statusCode(400);

        assertEquals(0, rowCount("ledger_entry"));
        assertEquals("Open", jdbcTemplate.queryForObject(
                "SELECT period_status FROM accounting_period WHERE id=202601", String.class));
    }

    @Test
    void test_close_rechecks_drafts_when_new_entries_follow_precheck() {
        api(chief).post("/api/periods/202601/check").then().statusCode(204);
        create().then().statusCode(200);

        close(chief).then().statusCode(400);
    }

    @Test
    void test_closed_period_keeps_digest_when_mutations_are_retried() {
        String number = create().then().statusCode(200).extract().path("number");
        String path = VOUCHERS + "/" + number;
        api(accountant).post(path + "/post").then().statusCode(200);
        String digest = close(cfo).then().statusCode(200).extract().path("hashDigest");

        create().then().statusCode(400);
        api(accountant).body(voucher("2026-02-14", "100")).put(path).then().statusCode(400);
        api(accountant).post(path + "/post").then().statusCode(400);
        close(chief).then().statusCode(400);

        assertEquals(2, rowCount("ledger_entry"));
        assertEquals(digest, jdbcTemplate.queryForObject(
                "SELECT hash_digest FROM accounting_period WHERE id=202601", String.class));
    }

    @Test
    void test_empty_digest_when_confirmed_after_denied_attempts() {
        for (String cookie : List.of(admin, accountant)) close(cookie).then().statusCode(403);
        api(cfo).body(Map.of("confirmed", false)).post("/api/periods/202601/close").then().statusCode(400);

        close(chief).then().statusCode(200).body("hashDigest", equalTo(SessionTokens.digest("[]")));
    }
}
