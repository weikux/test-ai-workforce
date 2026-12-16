package com.tw.auction.accounting;

import com.tw.auction.audit.AuditTrail;
import com.tw.auction.authentication.account.UserAccount;
import com.tw.auction.foundation.Permission;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static com.tw.auction.accounting.Voucher.*;
import static com.tw.auction.foundation.BusinessRule.require;
import static com.tw.auction.foundation.Permission.*;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class VoucherJournal {
    private final JdbcTemplate db;
    private final Permission.Access access;
    private final FiscalCalendar calendar;
    private final AuditTrail audit;
    private final Clock clock;

    public Voucher create(Input request) {
        UserAccount actor = access.require(WRITE_VOUCHERS);
        request.validate();
        int period = calendar.locate(request.getDate()).getId();
        calendar.lockOpen(period);
        String number = "VC" + request.getDate().getYear() + "-" + UUID.randomUUID().toString().replace("-", "");
        Instant time = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        db.update("INSERT INTO voucher(voucher_no,voucher_date,period_id,description,voucher_status,created_by,created_at)"
                + " VALUES(?,?,?,?,'Draft',?,?)", number, request.getDate(), period,
                request.getDescription(), actor.getId(), Timestamp.from(time));
        saveLines(number, request.getLines());
        audit.record(actor, time, AuditTrail.Action.VOUCHER_CREATE, AuditTrail.ObjectType.VOUCHER, number, number);
        return detail(number);
    }

    public Voucher edit(String number, Input request) {
        access.require(WRITE_VOUCHERS);
        request.validate();
        int destination = calendar.locate(request.getDate()).getId();
        lockDraft(number, destination);
        db.update("UPDATE voucher SET voucher_date=?, period_id=?, description=? WHERE voucher_no=?",
                request.getDate(), destination, request.getDescription(), number);
        db.update("DELETE FROM voucher_line WHERE voucher_no=?", number);
        saveLines(number, request.getLines());
        return detail(number);
    }

    public Voucher post(String number) {
        UserAccount actor = access.require(WRITE_VOUCHERS);
        lockDraft(number, null);
        require(detail(number).balanced(), "Tổng Nợ và Có không cân bằng");
        Instant time = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        db.update("INSERT INTO ledger_entry(voucher_no,line_number,voucher_date,period_id,account_code,side,amount)"
                + " SELECT v.voucher_no,l.line_number,v.voucher_date,v.period_id,l.account_code,l.side,l.amount"
                + " FROM voucher v JOIN voucher_line l ON l.voucher_no=v.voucher_no WHERE v.voucher_no=?", number);
        db.update("UPDATE voucher SET voucher_status='Posted',posted_by=?,posted_at=? WHERE voucher_no=?",
                actor.getId(), Timestamp.from(time), number);
        audit.record(actor, time, AuditTrail.Action.VOUCHER_POST, AuditTrail.ObjectType.VOUCHER, number, number);
        return detail(number);
    }

    // Lock all affected periods in ascending order before locking the voucher.
    private void lockDraft(String number, Integer destination) {
        int original = db.queryForList("SELECT period_id FROM voucher WHERE voucher_no=?", Integer.class, number)
                .stream().findFirst().orElseThrow(VoucherJournal::notFound);
        calendar.lockOpen(original, destination == null ? original : destination);
        db.queryForObject("SELECT period_id,voucher_status FROM voucher WHERE voucher_no=? FOR UPDATE", (r, i) -> {
            require(r.getInt(1) == original, "Chứng từ đã thay đổi, vui lòng tải lại");
            require(Status.Draft.name().equals(r.getString(2)), "Chứng từ đã ghi sổ");
            return original;
        }, number);
    }

    private void saveLines(String number, List<Line> lines) {
        List<Object[]> values = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            values.add(new Object[]{number, i + 1, line.getAccount().strip(), line.getSide().name(),
                    new BigDecimal(line.getAmount())});
        }
        db.batchUpdate("INSERT INTO voucher_line(voucher_no,line_number,account_code,side,amount) VALUES(?,?,?,?,?)", values);
    }

    public Voucher detail(String number) {
        access.require(READ_VOUCHERS);
        return read("v.voucher_no=?", number).stream().findFirst().orElseThrow(VoucherJournal::notFound);
    }

    public List<Voucher> list(int periodId) {
        access.require(READ_VOUCHERS);
        return periodContents(periodId);
    }

    List<Voucher> periodContents(int periodId) {
        return read("v.period_id=?", periodId);
    }

    private List<Voucher> read(String predicate, Object value) {
        String query = "SELECT v.*, l.account_code,l.side,l.amount FROM voucher v LEFT JOIN voucher_line l"
                + " ON l.voucher_no=v.voucher_no WHERE " + predicate + " ORDER BY v.voucher_no,l.line_number";
        Map<String, Voucher> results = new LinkedHashMap<>();
        db.query(query, r -> {
            String number = r.getString("voucher_no");
            Voucher item = results.get(number);
            if (item == null) {
                Timestamp posted = r.getTimestamp("posted_at");
                item = new Voucher(number, r.getDate("voucher_date").toLocalDate(), r.getString("description"),
                        new ArrayList<>(), Status.valueOf(r.getString("voucher_status")), r.getString("created_by"),
                        r.getTimestamp("created_at").toInstant(), r.getString("posted_by"),
                        posted == null ? null : posted.toInstant());
                results.put(number, item);
            }
            if (r.getString("side") != null) {
                item.getLines().add(new Line(r.getString("account_code"), Side.valueOf(r.getString("side")),
                        r.getBigDecimal("amount").toPlainString()));
            }
        }, value);
        return List.copyOf(results.values());
    }

    private static EntityNotFoundException notFound() {
        return new EntityNotFoundException("Không tìm thấy chứng từ");
    }
}
