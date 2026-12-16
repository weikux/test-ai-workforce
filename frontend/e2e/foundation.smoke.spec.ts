import { expect, test } from "@playwright/test";
import { loginAs, logout } from "./login-flow";

test("test_preserves_posted_entry_when_chief_closes_period", async ({ page }, testInfo) => {
  const email = "chief@e2e.example.com";
  const password = "Chief2026pw";
  const button = (name: string) => page.getByRole("button", { name, exact: true });
  const nav = (name: string) =>
    page.getByRole("navigation").getByRole("link", { name, exact: true }).click();
  const dialog = page.getByRole("dialog");
  await loginAs(page);
  await nav("Hồ sơ công ty");
  await button("Chỉnh sửa").click();
  await page.getByLabel("Tên công ty").fill("Công ty Sổ Việt");
  await page.getByLabel(/Mã số thuế/).fill("0101234567");
  await page.getByLabel("Địa chỉ").fill("Hà Nội");
  await page.getByLabel("Ngày bắt đầu năm tài chính").selectOption("01-01");
  await button("Lưu hồ sơ").click();
  await expect(page.getByText("0101234567")).toBeVisible();

  await nav("Người dùng");
  await button("Thêm người dùng").click();
  await dialog.getByLabel("Họ và tên").fill("Nguyễn Thị Lan");
  await dialog.getByLabel("Email").fill(email);
  await dialog.getByLabel("Vai trò").selectOption("CHIEF_ACCOUNTANT");
  await dialog.getByRole("button", { name: "Thêm người dùng" }).click();
  const token = await dialog.locator("code").innerText();
  await button("Đã lưu mã").click();
  await logout(page);
  await page.getByRole("link", { name: /Quên mật khẩu/ }).click();
  await expect(page.getByRole("heading", { name: "Thiết lập mật khẩu" })).toBeVisible();
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mã thiết lập").fill(token);
  await page.getByLabel(/Mật khẩu mới/).fill(password);
  await button("Lưu mật khẩu").click();
  await expect(page.getByRole("status")).toBeVisible();
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Mật khẩu").fill(password);
  await button("Đăng nhập").click();
  await nav("Kỳ kế toán");
  await button("Tạo năm tài chính").click();
  await page.getByLabel("Năm bắt đầu").fill("2026");
  await button("Tạo 12 kỳ").click();
  await expect(page.getByText("Open", { exact: true })).toHaveCount(12);

  await nav("Chứng từ");
  await page.getByRole("combobox").selectOption({ label: "01/01/2026 – 31/01/2026 · Open" });
  await button("Tạo chứng từ").click();
  await page.getByLabel("Ngày chứng từ").fill("10/01/2026");
  await page.getByLabel("Diễn giải").fill("Ghi nhận doanh thu");
  for (const [row, account] of ["111", "511"].entries()) {
    await dialog.getByLabel("Tài khoản").nth(row).fill(account);
    await dialog.getByLabel("Số tiền (₫)").nth(row).fill("1.000.000");
  }
  await button("Lưu nháp").click();
  await expect(page.getByText("Bản nháp", { exact: true })).toBeVisible();
  await nav("Kỳ kế toán");
  const first = page.getByRole("row").filter({ hasText: "01/01/2026" });
  await first.getByRole("button").click();
  await expect(page.getByRole("alert")).toContainText("chưa ghi sổ");
  await nav("Chứng từ");
  await page.getByRole("combobox").selectOption({ label: "01/01/2026 – 31/01/2026 · Open" });
  await page.getByRole("row").filter({ hasText: "Ghi nhận doanh thu" }).getByRole("button").click();
  await button("Ghi sổ").click();
  await button("Xác nhận ghi sổ").click();
  await expect(page.getByText("Đã ghi sổ")).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath("posted.png") });
  await nav("Kỳ kế toán");
  await first.getByRole("button").click();
  await button("Xác nhận khóa sổ").click();
  await expect(first).toContainText("Closed");
  await first.locator("summary").click();
  await expect(first.locator("code")).toHaveText(/^[a-f0-9]{64}$/);
  await page.screenshot({ path: testInfo.outputPath("closed.png") });
  await nav("Nhật ký hoạt động");
  await expect(page.getByRole("table")).toContainText("Ghi sổ");
  await page.screenshot({ path: testInfo.outputPath("foundation-audit.png") });
});
