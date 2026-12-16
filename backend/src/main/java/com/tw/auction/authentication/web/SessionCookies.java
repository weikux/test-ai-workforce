package com.tw.auction.authentication.web;

import com.tw.auction.authentication.SessionExpiryPolicy;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

/**
 * 会话 Cookie 的属性（design D-8）：名称 AUTH_SESSION，Path=/，不设 Domain，HttpOnly，SameSite=Strict，
 * 全部 Cookie 带 Secure。保持登录带 Max-Age=2592000；未保持登录不带 Max-Age / Expires，是会话 Cookie。
 */
final class SessionCookies {

    private static final Duration KEEP_LOGIN_MAX_AGE = SessionExpiryPolicy.KEEP_LOGIN_LIFETIME;

    private SessionCookies() {
    }

    /** 生成可直接写进 Set-Cookie 的头值。 */
    static String issue(String token, boolean keepLogin) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(SessionCookieFilter.COOKIE_NAME, token)
                .path("/")
                .httpOnly(true)
                .sameSite("Strict")
                .secure(true);
        if (keepLogin) {
            builder.maxAge(KEEP_LOGIN_MAX_AGE);
        }
        return builder.build().toString();
    }

    /** 让浏览器立刻丢掉 Cookie：同名、空值、Max-Age=0。 */
    static String clear() {
        return ResponseCookie.from(SessionCookieFilter.COOKIE_NAME, "")
                .path("/")
                .httpOnly(true)
                .sameSite("Strict")
                .secure(true)
                .maxAge(Duration.ZERO)
                .build().toString();
    }
}
