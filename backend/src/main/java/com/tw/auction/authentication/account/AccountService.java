package com.tw.auction.authentication.account;

import com.tw.auction.audit.AuditTrail;
import com.tw.auction.authentication.EmailNormalizer;
import com.tw.auction.authentication.PasswordPolicy;
import com.tw.auction.authentication.session.SessionTokens;
import com.tw.auction.foundation.Permission;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.tw.auction.authentication.account.AccountController.*;
import static com.tw.auction.audit.AuditTrail.Action.*;
import static com.tw.auction.foundation.BusinessRule.require;
import static com.tw.auction.foundation.Permission.MANAGE_USERS;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class AccountService {
    private static final String INVALID_TOKEN = "Mã đặt mật khẩu không hợp lệ hoặc đã hết hạn";
    private final JdbcTemplate db;
    private final Permission.Access access;
    private final AuditTrail audit;
    private final Clock clock;
    private final UserAccountRepository accounts;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    public List<View> list() {
        access.require(MANAGE_USERS);
        return accounts.findAll().stream()
                .map(a -> new View(a.getId(), a.getEmail(), a.getDisplayName(), a.getRole(), a.isEnabled()))
                .collect(Collectors.toList());
    }

    public String create(Create input) {
        UserAccount admin = lockManagement();
        String email = EmailNormalizer.normalize(input.getEmail());
        require(input.getDisplayName() != null && !input.getDisplayName().isBlank()
                && input.getDisplayName().length() <= 100, "Tên không hợp lệ");
        require(input.getRole() != null, "Vui lòng chọn vai trò");
        require(accounts.findByEmail(email).isEmpty(), "Email đã được sử dụng");
        String id = UUID.randomUUID().toString().replace("-", "");
        db.update("INSERT INTO user_account(id,email,display_name,password_hash,enabled,is_system_admin,created_at,role_code)"
                + " VALUES(?,?,?,?,?,?,?,?)", id, email, input.getDisplayName().strip(), "!", true,
                input.getRole() == Role.ADMIN, Timestamp.from(clock.instant()), input.getRole().name());
        audit.record(admin, clock.instant(), CREATE_ACCOUNT, AuditTrail.ObjectType.ACCOUNT, id, email);
        return issue(id);
    }

    public void modify(String id, Changes changes) {
        UserAccount admin = lockManagement();
        UserAccount target = target(id);
        Role role = changes.getRole() == null ? target.getRole() : changes.getRole();
        boolean enabled = changes.getEnabled() == null ? target.isEnabled() : changes.getEnabled();
        if (target.isSystemAdmin() && target.isEnabled() && (!enabled || role != Role.ADMIN)) {
            require(db.queryForObject("SELECT COUNT(*) FROM user_account WHERE enabled=true AND is_system_admin=true",
                    Integer.class) > 1, "Phải giữ ít nhất một quản trị viên đang hoạt động");
        }
        db.update("UPDATE user_account SET role_code=?, is_system_admin=?, enabled=? WHERE id=?",
                role.name(), role == Role.ADMIN, enabled, id);
        if (!enabled) {
            revoke(id);
        }
        if (role != target.getRole()) {
            audit.record(admin, clock.instant(), CHANGE_ROLE, AuditTrail.ObjectType.ACCOUNT, id, target.getEmail());
        }
        if (enabled != target.isEnabled()) {
            audit.record(admin, clock.instant(), enabled ? ENABLE : DISABLE, AuditTrail.ObjectType.ACCOUNT, id, target.getEmail());
        }
    }

    public String reset(String id) {
        UserAccount admin = lockManagement();
        UserAccount target = target(id);
        db.update("UPDATE user_account SET password_hash='!' WHERE id=?", id);
        revoke(id);
        audit.record(admin, clock.instant(), RESET, AuditTrail.ObjectType.ACCOUNT, id, target.getEmail());
        return issue(id);
    }

    public void setPassword(Setup input) {
        require(input.getEmail() != null && !input.getEmail().isBlank() && input.getEmail().length() <= 254
                && input.getToken() != null && input.getToken().length() == 43, INVALID_TOKEN);
        require(PasswordPolicy.accepts(input.getPassword()),
                "Mật khẩu cần 8–64 ký tự, chữ hoa, chữ thường, chữ số và không có khoảng trắng");
        String email = EmailNormalizer.normalize(input.getEmail());
        int count = db.update("DELETE FROM password_setup WHERE account_id=(SELECT id FROM user_account WHERE email=?)"
                + " AND token_hash=? AND expires_at>?", email, SessionTokens.digest(input.getToken()),
                Timestamp.from(clock.instant()));
        require(count == 1, INVALID_TOKEN);
        db.update("UPDATE user_account SET password_hash=? WHERE email=?", encoder.encode(input.getPassword()), email);
    }

    private String issue(String id) {
        String token = SessionTokens.generate(random);
        db.update("DELETE FROM password_setup WHERE account_id=?", id);
        db.update("INSERT INTO password_setup(account_id,token_hash,expires_at) VALUES(?,?,?)",
                id, SessionTokens.digest(token), Timestamp.from(clock.instant().plus(Duration.ofDays(1))));
        return token;
    }

    private void revoke(String id) {
        db.update("DELETE FROM login_session WHERE account_id=?", id);
    }

    private UserAccount lockManagement() {
        db.queryForObject("SELECT id FROM admin_init_lock WHERE id=1 FOR UPDATE", Integer.class);
        return access.require(MANAGE_USERS);
    }

    private UserAccount target(String id) {
        return accounts.findById(id).orElseThrow(() -> new javax.persistence.EntityNotFoundException("Không tìm thấy tài khoản"));
    }
}
