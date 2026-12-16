package com.tw.auction.authentication;

import com.tw.auction.authentication.account.Role;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

abstract class FoundationFixture extends FunctionalTestBase {
    protected String admin;
    protected String chief;
    protected String accountant;
    protected String cfo;

    @BeforeEach
    void arrangeCompany() {
        for (String table : List.of("password_setup", "ledger_entry", "voucher_line", "voucher",
                "accounting_period", "fiscal_year")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
        jdbcTemplate.update("UPDATE company_profile SET fiscal_month=1, company_name='Test' WHERE id=1");
        admin = session(Role.ADMIN);
        chief = session(Role.CHIEF_ACCOUNTANT);
        accountant = session(Role.ACCOUNTANT);
        cfo = session(Role.CFO);
        api(chief).body(Map.of("year", 2026)).post("/api/fiscal-years").then().statusCode(200);
    }

    private String session(Role role) {
        String id = newId();
        jdbcTemplate.update("INSERT INTO user_account(id,email,display_name,password_hash,enabled,is_system_admin,created_at,role_code)"
                        + " VALUES(?,?,?,'!',true,?,CURRENT_TIMESTAMP,?)",
                id, role.name().toLowerCase() + "@x.com", role.name(), role == Role.ADMIN, role.name());
        return givenSession(id, false);
    }

    protected RequestSpecification api(String cookie) {
        return given().contentType(ContentType.JSON).cookie(SESSION_COOKIE_NAME, cookie)
                .header("X-Forwarded-Proto", "https");
    }

    protected Map<String, Object> voucher(String date, String credit) {
        return Map.of("date", date, "description", "Thu", "lines", List.of(
                Map.of("account", "111", "side", "DEBIT", "amount", "100"),
                Map.of("account", "112", "side", "CREDIT", "amount", credit)));
    }

    protected Response create() {
        return api(accountant).body(voucher("2026-01-10", "100")).post("/api/vouchers");
    }

    protected Response close(String session) {
        return api(session).body(Map.of("confirmed", true)).post("/api/periods/202601/close");
    }
}
