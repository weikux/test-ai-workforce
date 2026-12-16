import { expect, test } from "@playwright/test";
import { loginAs, logout } from "./login-flow";

test("test_sends_only_read_requests_when_chief_views_audit_trail", async ({ page }) => {
  await loginAs(page);
  const email = "reviewer@e2e.example.com";
  const password = "Review2026pw";
  const created = await page.request.post("/api/accounts", {
    data: { displayName: "Trần Hà", email, role: "CHIEF_ACCOUNTANT" },
  });
  expect(created.ok()).toBe(true);
  const { token } = await created.json();
  const setup = await page.request.post("/api/auth/set-password", {
    data: { email, password, token },
  });
  expect(setup.ok()).toBe(true);
  await logout(page);
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu").fill(password);
  await page.getByRole("button", { name: "Đăng nhập" }).click();
  const methods: string[] = [];
  page.on("request", (request) => {
    if (new URL(request.url()).pathname.startsWith("/api/audit")) methods.push(request.method());
  });
  await page.getByRole("navigation").getByRole("link", { name: "Nhật ký hoạt động" }).click();
  await expect(page.getByRole("table")).toBeVisible();
  await expect(page.getByRole("button", { name: /Sửa|Xóa|Xuất|Chỉnh sửa/ })).toHaveCount(0);
  await expect(page.getByRole("table").locator("button,a,input")).toHaveCount(0);
  expect(methods).toEqual(["GET"]);
});
