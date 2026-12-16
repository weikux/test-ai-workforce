package com.tw.auction.accounting;

import com.tw.auction.audit.AuditTrail;
import com.tw.auction.authentication.account.UserAccount;
import com.tw.auction.foundation.Permission;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;

import static com.tw.auction.foundation.BusinessRule.require;
import static com.tw.auction.foundation.Permission.*;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class FiscalCalendar {
    private final JdbcTemplate db;
    private final Permission.Access access;
    private final AuditTrail audit;
    private final Clock clock;

    private static final RowMapper<Period> PERIOD = (r, i) -> {
        Timestamp timestamp = r.getTimestamp("closed_at");
        return new Period(r.getInt("id"), r.getInt("start_year"), r.getDate("start_date").toLocalDate(),
                r.getDate("end_date").toLocalDate(), r.getString("period_status"), r.getString("closed_by"),
                timestamp == null ? null : timestamp.toInstant(), r.getString("hash_digest"));
    };

    public Optional<CompanyProfile> company() {
        access.require(READ_COMPANY);
        return db.query("SELECT * FROM company_profile WHERE fiscal_month IS NOT NULL", (r, i) -> {
            CompanyProfile profile = new CompanyProfile();
            profile.setName(r.getString("company_name"));
            profile.setAddress(r.getString("address"));
            profile.setTaxCode(r.getString("tax_code"));
            profile.setLogo(r.getString("logo"));
            profile.setFiscalYearStart(String.format(Locale.ROOT, "%02d-01", r.getInt("fiscal_month")));
            return profile;
        }).stream().findFirst();
    }

    public CompanyProfile save(CompanyProfile profile) {
        UserAccount actor = access.require(WRITE_COMPANY);
        int month = profile.validate();
        Integer previous = lockCompany();
        if (previous != null && previous != month) {
            require(db.queryForObject("SELECT COUNT(*) FROM accounting_period", Integer.class) == 0,
                    "Không thể đổi ngày bắt đầu khi đã có kỳ kế toán");
        }
        db.update("UPDATE company_profile SET company_name=?, tax_code=?, address=?, logo=?, fiscal_month=? WHERE id=1",
                profile.getName().strip(), profile.getTaxCode(), profile.getAddress().strip(), profile.getLogo(), month);
        audit.record(actor, clock.instant(), AuditTrail.Action.COMPANY, AuditTrail.ObjectType.COMPANY, "1", profile.getName());
        return company().orElseThrow();
    }

    private Integer lockCompany() {
        return db.queryForObject("SELECT fiscal_month FROM company_profile WHERE id=1 FOR UPDATE", Integer.class);
    }

    public List<Period> createYear(int year) {
        access.require(CREATE_YEAR);
        Integer month = lockCompany();
        require(month != null && month >= 1 && month <= 12, "Cần thiết lập ngày bắt đầu năm tài chính");
        require(year >= 1000 && year <= 9998, "Năm tài chính không hợp lệ");
        LocalDate first = LocalDate.of(year, month, 1);
        LocalDate last = first.plusYears(1).minusDays(1);
        require(db.queryForObject("SELECT COUNT(*) FROM fiscal_year WHERE start_year=? OR (start_date<=? AND end_date>=?)",
                Integer.class, year, last, first) == 0, "Năm tài chính đã tồn tại");
        db.update("INSERT INTO fiscal_year(start_year,start_date,end_date) VALUES(?,?,?)", year, first, last);
        for (int i = 0; i < 12; i++) {
            LocalDate date = first.plusMonths(i);
            db.update("INSERT INTO accounting_period(id,start_year,start_date,end_date,period_status)"
                    + " VALUES(?,?,?,?,'Open')", year * 100 + i + 1, year, date, date.plusMonths(1).minusDays(1));
        }
        return periods(year);
    }

    public List<Period> periods(Integer year) {
        access.require(READ_PERIODS);
        return year == null ? db.query("SELECT * FROM accounting_period ORDER BY start_date", PERIOD)
                : db.query("SELECT * FROM accounting_period WHERE start_year=? ORDER BY start_date", PERIOD, year);
    }

    public Period locate(LocalDate date) {
        access.require(READ_PERIODS);
        return db.query("SELECT * FROM accounting_period WHERE start_date<=? AND end_date>=?", PERIOD, date, date)
                .stream().findFirst().orElseThrow(() ->
                        new com.tw.auction.foundation.BusinessRule("Ngày không thuộc kỳ kế toán nào"));
    }

    Period read(int id, boolean lock) {
        String query = "SELECT * FROM accounting_period WHERE id=?" + (lock ? " FOR UPDATE" : "");
        return db.query(query, PERIOD, id).stream().findFirst()
                .orElseThrow(() -> new javax.persistence.EntityNotFoundException("Không tìm thấy kỳ kế toán"));
    }

    void lockOpen(int... periods) {
        IntStream.of(periods).distinct().sorted().forEach(id -> read(id, true).requireOpen());
    }

    @Value
    public static class Period {
        int id;
        int year;
        LocalDate startDate;
        LocalDate endDate;
        String status;
        String closedBy;
        Instant closedAt;
        String hashDigest;

        void requireOpen() {
            require("Open".equals(status), "Kỳ kế toán đã đóng");
        }
    }
}
