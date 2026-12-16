package com.tw.auction.accounting;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tw.auction.audit.AuditTrail;
import com.tw.auction.authentication.account.UserAccount;
import com.tw.auction.authentication.session.SessionTokens;
import com.tw.auction.foundation.Permission;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static com.tw.auction.foundation.BusinessRule.require;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PeriodClosing {
    private final Permission.Access access;
    private final FiscalCalendar calendar;
    private final VoucherJournal journal;
    private final JdbcTemplate db;
    private final Clock clock;
    private final AuditTrail audit;
    private final ObjectMapper mapper;

    public void check(int period) {
        access.require(Permission.CLOSE_PERIOD);
        calendar.read(period, false).requireOpen();
        validate(journal.periodContents(period));
    }

    public FiscalCalendar.Period close(int period, boolean confirmed) {
        UserAccount actor = access.require(Permission.CLOSE_PERIOD);
        require(confirmed, "Cần xác nhận đóng kỳ");
        calendar.lockOpen(period);
        List<Voucher> entries = journal.periodContents(period);
        validate(entries);
        Instant time = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        db.update("UPDATE accounting_period SET period_status='Closed', closed_by=?, closed_at=?, hash_digest=? WHERE id=?",
                actor.getId(), Timestamp.from(time), digest(entries), period);
        audit.record(actor, time, AuditTrail.Action.PERIOD_CLOSE, AuditTrail.ObjectType.ACCOUNTING_PERIOD, Integer.toString(period), Integer.toString(period));
        return calendar.read(period, false);
    }

    private static void validate(List<Voucher> entries) {
        List<String> errors = new ArrayList<>();
        if (entries.stream().anyMatch(v -> v.getStatus() != Voucher.Status.Posted)) {
            errors.add("Còn chứng từ chưa ghi sổ");
        }
        if (entries.stream().anyMatch(v -> !v.balanced())) {
            errors.add("Có chứng từ không cân bằng Nợ và Có");
        }
        require(errors.isEmpty(), String.join(". ", errors));
    }

    private String digest(List<Voucher> entries) {
        List<Object> rows = new ArrayList<>();
        for (Voucher v : entries) {
            rows.add(List.of(v.getNumber(), v.getDate().toString(), v.getDescription(), v.getStatus().name(),
                    v.getLines().stream().map(l -> List.of(l.getAccount(), l.getSide().name(), l.getAmount()))
                            .collect(Collectors.toList())));
        }
        try {
            return SessionTokens.digest(mapper.writeValueAsString(rows));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Cannot encode period contents", error);
        }
    }
}
