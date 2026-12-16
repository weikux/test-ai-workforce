package com.tw.auction.audit;

import com.tw.auction.authentication.account.UserAccount;
import com.tw.auction.foundation.BusinessRule;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;


@Service
@RequiredArgsConstructor
public class AuditTrail {
    public enum Action {
        VOUCHER_CREATE("voucher_create", "Tạo"), VOUCHER_POST("voucher_post", "Ghi sổ"),
        PERIOD_CLOSE("period_close", "Đóng kỳ"), TEST_EVENT_CREATE("test_event_create", "Sự kiện kiểm thử"),
        CREATE_ACCOUNT("account_create", "Tạo tài khoản"), CHANGE_ROLE("role_change", "Đổi vai trò"),
        ENABLE("account_enable", "Kích hoạt tài khoản"), DISABLE("account_disable", "Vô hiệu hóa tài khoản"),
        RESET("password_reset", "Đặt lại mật khẩu"), COMPANY("company_update", "Cập nhật công ty");
        public final String code;
        public final String label;
        Action(String code, String label) { this.code = code; this.label = label; }
    }
    public enum ObjectType {
        VOUCHER("voucher", "Chứng từ"), ACCOUNTING_PERIOD("accounting_period", "Kỳ kế toán"),
        TEST_EVENT("test_event", "Sự kiện kiểm thử"), ACCOUNT("account", "Tài khoản"),
        COMPANY("company", "Công ty");
        public final String code;
        public final String label;
        ObjectType(String code, String label) { this.code = code; this.label = label; }
    }

    private final JdbcTemplate db;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UserAccount operator, Instant time, Action action, String object) {
        record(operator, time, action, objectType(action), object, object);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UserAccount operator, Instant time, Action action, ObjectType type, String id) {
        record(operator, time, action, type, id, null);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UserAccount operator, Instant time, Action action, ObjectType type, String id, String label) {
        if (operator == null || operator.getId() == null || operator.getId().isBlank()
                || time == null || action == null || type == null || id == null || id.isBlank()) {
            throw new IllegalArgumentException("Incomplete audit event");
        }
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        BusinessRule.require(current != null && current.isAuthenticated()
                && operator.getId().equals(current.getName()), "Người thao tác phải là tài khoản đang đăng nhập");
        db.update("INSERT INTO audit.audit_record(operator_account_id,operator_name,occurred_at,action_code,object_ref,"
                        + "action,object_type,object_id,object_label) VALUES (?,?,?,?,?,?,?,?,?)",
                operator.getId(), operator.getDisplayName(), Timestamp.from(time), action.name(), id,
                action.code, type.code, id, label);
    }

    private static ObjectType objectType(Action action) {
        if (action == Action.VOUCHER_CREATE || action == Action.VOUCHER_POST) return ObjectType.VOUCHER;
        if (action == Action.PERIOD_CLOSE) return ObjectType.ACCOUNTING_PERIOD;
        if (action == Action.TEST_EVENT_CREATE) return ObjectType.TEST_EVENT;
        if (action == Action.COMPANY) return ObjectType.COMPANY;
        return ObjectType.ACCOUNT;
    }
}
