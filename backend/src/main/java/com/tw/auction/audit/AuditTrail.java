package com.tw.auction.audit;

import com.tw.auction.authentication.account.UserAccount;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuditTrail {
    public enum Action {
        CREATE_ACCOUNT("Tạo tài khoản"), CHANGE_ROLE("Đổi vai trò"), ENABLE("Kích hoạt tài khoản"),
        DISABLE("Vô hiệu hóa tài khoản"), RESET("Đặt lại mật khẩu"), COMPANY("Cập nhật công ty"),
        CREATE_VOUCHER("Tạo chứng từ"), POST_VOUCHER("Ghi sổ chứng từ"), CLOSE("Đóng kỳ");
        final String label;
        Action(String label) { this.label = label; }
    }

    private final JdbcTemplate db;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UserAccount operator, Instant time, Action action, String object) {
        db.update("INSERT INTO audit.audit_record(operator_account_id,operator_name,occurred_at,action_code,object_ref)"
                + " VALUES (?,?,?,?,?)", operator.getId(), operator.getDisplayName(), Timestamp.from(time),
                action.name(), object);
    }
}
