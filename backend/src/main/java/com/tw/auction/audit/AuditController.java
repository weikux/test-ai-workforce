package com.tw.auction.audit;

import com.tw.auction.foundation.Permission;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

import static com.tw.auction.foundation.BusinessRule.require;

@RestController
@RequiredArgsConstructor
public class AuditController {
    private final Permission.Access access;
    private final JdbcTemplate db;

    @GetMapping("/api/audit-records")
    public Page history(@RequestParam(required = false) Long after, @RequestParam(defaultValue = "50") int limit) {
        access.require(Permission.READ_AUDIT);
        require(limit > 0 && limit <= 200, "Số dòng mỗi trang phải từ 1 đến 200");
        String query = "SELECT * FROM audit.audit_record";
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (after != null) {
            List<java.sql.Timestamp> cursor = db.queryForList(
                    "SELECT occurred_at FROM audit.audit_record WHERE id=?", java.sql.Timestamp.class, after);
            require(!cursor.isEmpty(), "Con trỏ không hợp lệ");
            query += " WHERE occurred_at < ? OR (occurred_at = ? AND id < ?)";
            args.addAll(List.of(cursor.get(0), cursor.get(0), after));
        }
        args.add(limit + 1);
        List<Entry> entries = db.query(query + " ORDER BY occurred_at DESC, id DESC LIMIT ?",
                (r, i) -> new Entry(r.getLong("id"), r.getString("operator_name"),
                        r.getTimestamp("occurred_at").toInstant(), AuditTrail.Action.valueOf(r.getString("action_code")).label,
                        r.getString("object_ref")), args.toArray());
        if (entries.size() <= limit) {
            return new Page(entries, null);
        }
        return new Page(entries.subList(0, limit), String.valueOf(entries.get(limit - 1).id));
    }

    @Value
    public static class Page {
        List<Entry> items;
        String nextAfter;
    }

    @Value
    public static class Entry {
        long id;
        String actor;
        Instant occurredAt;
        String action;
        String object;
    }
}
