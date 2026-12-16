import { expect, test } from "@playwright/test";
import { loginAs, logout } from "./login-flow";

test("test_rejects_audit_page_when_admin_opens_direct_link", async ({ page }) => {
  await loginAs(page);
  await expect(page.getByRole("navigation")).not.toContainText("Nhật ký hoạt động");
  await page.goto("/audit-records");
  await expect(page.getByRole("alert")).toContainText("không có quyền");
});

test("test_visits_every_read_only_audit_row_once_when_more_than_two_pages", async ({ page }) => {
  test.setTimeout(60000);
  await loginAs(page);
  const api = page.request;
  const email = "audit@e2e.example.com";
  const password = "Auditor2026pw";
  const created = await api.post("/api/accounts", {
    data: { displayName: "Phạm Văn An", email, role: "CHIEF_ACCOUNTANT" },
  });
  expect(created.ok()).toBe(true);
  const { token } = await created.json();
  expect(
    (await api.post("/api/auth/set-password", { data: { email, password, token } })).ok(),
  ).toBe(true);
  // Other specs share this disposable database. Start with exactly 120 records.
  await logout(page);
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu").fill(password);
  await page.getByRole("button", { name: "Đăng nhập" }).click();
  await expect(page.getByTestId("current-user-name")).toHaveText("Phạm Văn An");
  const existing = await api.get("/api/audit-records?limit=200");
  expect(existing.ok()).toBe(true);
  const before = (await existing.json()).items.length;
  for (let i = before; i < 120; i++) {
    const result = await api.put("/api/company", {
      data: {
        name: "Công ty " + i,
        taxCode: "0101234567",
        address: "Hà Nội",
        logo: null,
        fiscalYearStart: "01-01",
      },
    });
    expect(result.ok()).toBe(true);
  }
  await page.getByRole("navigation").getByRole("link", { name: "Nhật ký hoạt động" }).click();
  const next = page.getByRole("button", { name: "Trang sau" });
  const seen: string[] = [];
  for (let index = 1; index <= 3; index++) {
    await expect(page.getByText("Trang " + index, { exact: true })).toBeVisible();
    const table = page.getByRole("table");
    await expect(table.getByRole("button")).toHaveCount(0);
    await expect(table.getByRole("link")).toHaveCount(0);
    await expect(page.getByRole("searchbox")).toHaveCount(0);
    seen.push(
      ...(await table
        .locator("tbody tr")
        .evaluateAll((rows) => rows.map((row) => row.getAttribute("data-record-id")!))),
    );
    if (index < 3) await next.click();
  }
  await expect(next).toBeDisabled();
  expect(new Set(seen).size).toBe(120);
  expect(seen).toHaveLength(120);
});
