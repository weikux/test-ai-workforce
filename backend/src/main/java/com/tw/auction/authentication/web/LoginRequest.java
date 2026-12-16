package com.tw.auction.authentication.web;

import com.tw.auction.authentication.EmailNormalizer;
import com.tw.auction.authentication.PasswordPolicy;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 登录请求（design D-6）：{email, password, keepLogin}。
 * 这里只拦结构问题（缺字段、空白、超长）→ 400；密码是否符合组成规则不在登录阶段判断，那样会泄露信息，
 * 不符合规则的密码同样按凭据失败处理 → 401。超长输入在进入哈希计算之前就被拒绝。
 * 没有 toString：这个对象的字符串形式不该带着密码到处跑。
 */
@Getter
@Setter
public class LoginRequest {

    @NotBlank(message = "Vui lòng nhập email")
    @Size(max = EmailNormalizer.MAX_LENGTH, message = "Email tối đa 254 ký tự")
    private String email;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(max = PasswordPolicy.MAX_LENGTH, message = "Mật khẩu tối đa 64 ký tự")
    private String password;

    private boolean keepLogin;
}
