package com.tw.auction.foundation;

import com.tw.auction.authentication.account.Role;
import com.tw.auction.authentication.account.UserAccount;
import com.tw.auction.authentication.account.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;

import static com.tw.auction.authentication.account.Role.*;

public enum Permission {
    MANAGE_USERS(ADMIN),
    READ_COMPANY(ADMIN, ACCOUNTANT, CHIEF_ACCOUNTANT, CFO),
    WRITE_COMPANY(ADMIN, CHIEF_ACCOUNTANT),
    READ_PERIODS(ADMIN, ACCOUNTANT, CHIEF_ACCOUNTANT, CFO),
    CREATE_YEAR(CHIEF_ACCOUNTANT),
    CLOSE_PERIOD(CHIEF_ACCOUNTANT, CFO),
    READ_VOUCHERS(ACCOUNTANT, CHIEF_ACCOUNTANT, CFO),
    WRITE_VOUCHERS(ACCOUNTANT, CHIEF_ACCOUNTANT),
    READ_AUDIT(CHIEF_ACCOUNTANT);

    private final Set<Role> roles;

    Permission(Role... roles) {
        this.roles = Set.of(roles);
    }

    @Component
    @RequiredArgsConstructor
    public static class Access {
        private final UserAccountRepository accounts;

        public UserAccount require(Permission permission) {
            String id = SecurityContextHolder.getContext().getAuthentication().getName();
            return accounts.findById(id).filter(UserAccount::isEnabled)
                    .filter(account -> permission.roles.contains(account.getRole()))
                    .orElseThrow(() -> new AccessDeniedException("Bạn không có quyền thực hiện thao tác này"));
        }
    }
}
