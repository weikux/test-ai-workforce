package com.tw.auction.authentication.account;

import com.tw.auction.authentication.web.AuthController;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService service;

    @GetMapping("/accounts")
    public List<View> list() {
        return service.list();
    }

    @PostMapping("/accounts")
    public Map<String, String> create(@Valid @RequestBody Create request) {
        return Map.of("token", service.create(request));
    }

    @PatchMapping("/accounts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void modify(@PathVariable String id, @RequestBody Changes changes) {
        service.modify(id, changes);
    }

    @PostMapping("/accounts/{id}/reset")
    public Map<String, String> reset(@PathVariable String id) {
        return Map.of("token", service.reset(id));
    }

    @PostMapping("/auth/set-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPassword(@RequestBody Setup input, HttpServletRequest request) {
        AuthController.requireSecure(request);
        service.setPassword(input);
    }

    @Value
    public static class View {
        String id;
        String email;
        String displayName;
        Role role;
        boolean enabled;
    }

    @Getter @Setter
    public static class Create {
        @Email(message = "Email không hợp lệ")
        @NotBlank(message = "Vui lòng nhập email")
        @Size(max = 254, message = "Email tối đa 254 ký tự")
        private String email;
        private String displayName;
        private Role role;
    }

    @Getter @Setter
    public static class Changes {
        private Role role;
        private Boolean enabled;
    }

    @Getter @Setter
    public static class Setup {
        private String email;
        private String password;
        private String token;
    }
}
