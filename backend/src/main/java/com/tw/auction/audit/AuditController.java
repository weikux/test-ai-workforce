package com.tw.auction.audit;

import org.springframework.transaction.annotation.Transactional;
import com.tw.auction.foundation.Permission;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.tw.auction.foundation.BusinessRule.require;

@RestController
@RequiredArgsConstructor
public class AuditController {
    private static final DateTimeFormatter VIETNAMESE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    private final Permission.Access access;
    private final JdbcTemplate db;


    @Transactional(readOnly = true)
    @GetMapping("/api/audit-records")
    public Page history(@RequestParam(required = false) Long after, @RequestParam(defaultValue = "50") int limit) {
        access.require(Permission.READ_AUDIT);
        require(limit > 0 && limit <= 200, "Số dòng mỗi trang phải từ 1 đến 200");
        String query = "SELECT a.*, u.email FROM audit.audit_record a LEFT JOIN user_account u ON u.id=a.operator_account_id";
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (after != null) {
            List<java.sql.Timestamp> cursor = db.queryForList(
                    "SELECT occurred_at FROM audit.audit_record WHERE id=?", java.sql.Timestamp.class, after);
            require(!cursor.isEmpty(), "Con trỏ không hợp lệ");
            query += " WHERE occurred_at < ? OR (occurred_at = ? AND a.id < ?)";
            args.addAll(List.of(cursor.get(0), cursor.get(0), after));
        }
        args.add(limit + 1);
        List<Entry> entries = db.query(query + " ORDER BY occurred_at DESC, a.id DESC LIMIT ?",
                (r, i) -> {
                    Instant occurred = r.getTimestamp("occurred_at").toInstant();
                    Operator operator = new Operator(r.getString("operator_account_id"),
                            r.getString("email"), r.getString("operator_name"));
                    String action = r.getString("action");
                    String objectType = r.getString("object_type");
                    String objectId = r.getString("object_id");
                    String label = r.getString("object_label");
                    return new Entry(r.getLong("id"), operator, occurred.truncatedTo(java.time.temporal.ChronoUnit.SECONDS),
                            VIETNAMESE_TIME.format(occurred),
                            action, actionText(action), objectType, objectId,
                            label == null ? objectText(objectType, objectId) : label);
                }, args.toArray());
        if (entries.size() <= limit) return new Page(entries, null);
        return new Page(entries.subList(0, limit), String.valueOf(entries.get(limit - 1).id));
    }

    private static String actionText(String code) {
        for (AuditTrail.Action action : AuditTrail.Action.values()) {
            if (action.code.equals(code)) return action.label;
        }
        return code;
    }

    private static String objectText(String code, String id) {
        for (AuditTrail.ObjectType type : AuditTrail.ObjectType.values()) {
            if (type.code.equals(code)) return type.label + " " + id;
        }
        return code + " " + id;
    }

    @Value public static class Page { List<Entry> items; String nextAfter; }
    @Value public static class Operator { String accountId; String email; String displayName; }
    @Value public static class Entry {
        long id; Operator operator; Instant occurredAt; String occurredAtText;
        String action; String actionText; String objectType; String objectId; String objectText;
        public String getActor() { return operator.getDisplayName(); }
        public String getObject() { return objectText; }
    }
}
