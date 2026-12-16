import { http, HttpResponse } from "msw";

/** 测试夹具：一个已启用的账号 */
export const knownUser = {
  id: "u-0001",
  email: "acc@x.com",
  displayName: "Nguyễn Văn An",
  role: "ACCOUNTANT",
  password: "Abcd1234",
};

/**
 * 认证接口的默认响应（契约见 design D-6）。
 * 默认状态是「未登录」：`me` 返回 401 unauthenticated；用例按需用 `server.use` 覆盖。
 */
export const authHandlers = [
  http.post("*/api/auth/login", () =>
    HttpResponse.json(
      {
        error_code: "invalid_credentials",
        message: "Email hoặc mật khẩu không đúng.",
      },
      { status: 401 },
    ),
  ),
  http.get("*/api/auth/me", () =>
    HttpResponse.json(
      { error_code: "unauthenticated", message: "Vui lòng đăng nhập." },
      { status: 401 },
    ),
  ),
  http.post("*/api/auth/logout", () => new HttpResponse(null, { status: 204 })),
];
