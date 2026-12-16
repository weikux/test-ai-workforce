import { http, HttpResponse } from "msw";
import { MemoryRouter } from "react-router-dom";
import { afterAll, afterEach, beforeAll, it, expect, vi } from "vitest";
import { fireEvent, render, screen, within, waitFor } from "@testing-library/react";
import { server } from "@/test/server";
import { knownUser } from "@/test/handlers";
import { AuthProvider } from "@/features/auth";
import { denied, roles, type Role } from "@/entities/account";
import { AppRoutes } from "./AppRoutes";

const month = {
  year: 2026,
  id: 3,
  startDate: "2026-01-01",
  endDate: "2026-01-31",
  status: "Open",
};
const draft = {
  number: "VC001",
  status: "Draft",
  date: "2026-01-10",
  description: "Phiếu thu",
  createdAt: "2026-01-10T02:00Z",
  createdBy: knownUser.email,
  lines: [
    { account: "131", side: "DEBIT", amount: "1000" },
    { account: "111", side: "CREDIT", amount: "900" },
  ],
};
function app(path: string, role: Role = "CHIEF_ACCOUNTANT") {
  server.use(http.get("*/api/auth/me", () => HttpResponse.json({ ...knownUser, role })));
  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>,
  );
}
const button = (name: string) => screen.findByRole("button", { name });
const change = (input: HTMLElement, value: string) =>
  fireEvent.change(input, { target: { value } });
const noContent = () => new HttpResponse(null, { status: 204 });
beforeAll(() => server.listen({ onUnhandledFrame: "error" }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

it.each(["ADMIN", "CFO", "ACCOUNTANT", "CHIEF_ACCOUNTANT"] as const)(
  "test_filters_navigation_when_role_is_%s",
  async (role) => {
    app("/", role);
    const nav = within(await screen.findByRole("navigation"));
    expect(screen.getByText(roles[role])).toBeVisible();
    expect(!!nav.queryByText("Nhật ký hoạt động")).toBe(role === "CHIEF_ACCOUNTANT");
    expect(!!nav.queryByText("Người dùng")).toBe(role === "ADMIN");
    expect(!!nav.queryByText("Chứng từ")).toBe(role !== "ADMIN");
  },
);

it.each([
  ["/accounts", "ACCOUNTANT"],
  ["/audit-records", "CFO"],
  ["/vouchers", "ADMIN"],
] as const)("test_denies_deep_link_when_opening_%s_as_%s", async (path, role) => {
  app(path, role);
  expect(await screen.findByRole("alert")).toHaveTextContent(denied);
});

it("test_transmits_setup_code_only_in_request_body_when_setting_password", async () => {
  const setup = vi.fn(noContent);
  server.use(http.post("*/api/auth/set-password", setup));
  app("/set-password");
  change(screen.getByLabelText("Email"), knownUser.email);
  change(screen.getByLabelText("Mã thiết lập"), "one-time-code");
  change(screen.getByLabelText(/Mật khẩu mới/), knownUser.password);
  fireEvent.click(await button("Lưu mật khẩu"));
  expect(await screen.findByRole("status")).toHaveTextContent("Đã lưu mật khẩu mới");
  expect(setup).toHaveBeenCalledOnce();
});

it("test_hides_setup_credential_when_admin_dismisses_dialog", async () => {
  server.use(
    http.get("*/api/accounts", () => HttpResponse.json([{ ...knownUser, enabled: true }])),
    http.post("*/api/accounts/u-0001/reset", () => HttpResponse.json({ token: "one-time-code" })),
  );
  app("/accounts", "ADMIN");
  fireEvent.click(await button("Đặt lại mật khẩu"));
  fireEvent.click(
    within(await screen.findByRole("dialog")).getByRole("button", {
      name: "Đặt lại mật khẩu",
    }),
  );
  expect(await screen.findByText("one-time-code")).toBeVisible();
  fireEvent.click(await button("Đã lưu mã"));
  expect(screen.queryByText("one-time-code")).toBeNull();
});

it("test_denies_editing_when_cfo_opens_company", async () => {
  server.use(http.get("*/api/company", noContent));
  app("/company", "CFO");
  fireEvent.click(await button("Chỉnh sửa"));
  expect(await screen.findByRole("alert")).toHaveTextContent(denied);
  expect(screen.queryByRole("textbox")).toBeNull();
});

it("test_preserves_input_when_company_validation_fails", async () => {
  const message = "Mã số thuế không hợp lệ.";
  server.use(
    http.get("*/api/company", noContent),
    http.put("*/api/company", () => HttpResponse.json({ message }, { status: 400 })),
  );
  app("/company", "ADMIN");
  fireEvent.click(await button("Chỉnh sửa"));
  change(screen.getByLabelText(/Mã số thuế/), "01234");
  fireEvent.click(await button("Lưu hồ sơ"));
  expect(await screen.findByRole("alert")).toHaveTextContent(message);
  expect(screen.getByLabelText(/Mã số thuế/)).toHaveValue("01234");
});

it("test_blocks_confirmation_when_precheck_reports_drafts", async () => {
  const message = "Vẫn còn chứng từ nháp.";
  server.use(
    http.get("*/api/periods", () => HttpResponse.json([month])),
    http.post("*/api/periods/3/check", () => HttpResponse.json({ message }, { status: 409 })),
  );
  app("/periods");
  fireEvent.click(await button("Khóa sổ"));
  expect(await screen.findByRole("alert")).toHaveTextContent(message);
  expect(screen.queryByRole("dialog")).toBeNull();
});

it("test_never_submits_closure_when_cancelled", async () => {
  const close = vi.fn(noContent);
  server.use(
    http.get("*/api/periods", () => HttpResponse.json([month])),
    http.post("*/api/periods/3/check", noContent),
    http.post("*/api/periods/3/close", close),
  );
  app("/periods", "CFO");
  fireEvent.click(await button("Khóa sổ"));
  fireEvent.click(await button("Hủy"));
  expect(close).not.toHaveBeenCalled();
  expect(screen.getByText("Open")).toBeVisible();
});

it("test_reloads_closed_month_when_cfo_confirms", async () => {
  let closed = false;
  server.use(
    http.get("*/api/periods", () =>
      HttpResponse.json(
        closed
          ? [
              {
                ...month,
                status: "Closed",
                closedBy: "cfo@example.com",
                closedAt: "2026-02-01T02:00Z",
                hashDigest: "digest",
              },
            ]
          : [month],
      ),
    ),
    http.post("*/api/periods/3/check", noContent),
    http.post("*/api/periods/3/close", async ({ request }) => {
      closed = ((await request.json()) as { confirmed: boolean }).confirmed;
      return noContent();
    }),
  );
  app("/periods", "CFO");
  fireEvent.click(await button("Khóa sổ"));
  fireEvent.click(await button("Xác nhận khóa sổ"));
  expect(await screen.findByText("Closed")).toBeVisible();
  expect(screen.queryByRole("button", { name: "Khóa sổ" })).toBeNull();
});

it("test_hides_voucher_mutations_when_cfo_reads_draft", async () => {
  server.use(
    http.get("*/api/periods", () => HttpResponse.json([month])),
    http.get("*/api/vouchers", () => HttpResponse.json([draft])),
    http.get("*/api/vouchers/VC001", () => HttpResponse.json(draft)),
  );
  app("/vouchers", "CFO");
  fireEvent.click(await button("VC001"));
  expect(await screen.findByText("1.000", { selector: "td" })).toBeVisible();
  expect(screen.queryByRole("button", { name: /Ghi sổ|Sửa bản nháp|Tạo chứng từ/ })).toBeNull();
});

it("test_keeps_draft_when_server_rejects_unbalanced_posting", async () => {
  const message = "Tổng Nợ khác tổng Có.";
  server.use(
    http.get("*/api/periods", () => HttpResponse.json([month])),
    http.get("*/api/vouchers", () => HttpResponse.json([draft])),
    http.get("*/api/vouchers/VC001", () => HttpResponse.json(draft)),
    http.post("*/api/vouchers/VC001/post", () => HttpResponse.json({ message }, { status: 400 })),
  );
  app("/vouchers", "ACCOUNTANT");
  fireEvent.click(await button("VC001"));
  fireEvent.click(await button("Ghi sổ"));
  fireEvent.click(await button("Xác nhận ghi sổ"));
  expect(await screen.findByRole("alert")).toHaveTextContent(message);
  expect(screen.getByText("Bản nháp")).toBeVisible();
});

it("test_normalizes_local_amounts_and_date_when_saving_a_draft", async () => {
  let recorded: unknown;
  server.use(
    http.get("*/api/periods", () => HttpResponse.json([month])),
    http.get("*/api/vouchers", () => HttpResponse.json([])),
    http.post("*/api/vouchers", async ({ request }) => {
      recorded = await request.json();
      return HttpResponse.json(draft);
    }),
    http.get("*/api/vouchers/VC001", () => HttpResponse.json(draft)),
  );
  app("/vouchers", "ACCOUNTANT");
  await screen.findByText("Không có chứng từ trong kỳ này.");
  fireEvent.click(await button("Tạo chứng từ"));
  change(screen.getByLabelText("Ngày chứng từ"), "10/01/2026");
  change(screen.getByLabelText("Diễn giải"), draft.description);
  screen
    .getAllByLabelText("Tài khoản")
    .forEach((input, index) => change(input, draft.lines[index]!.account));
  screen
    .getAllByLabelText("Số tiền (₫)")
    .forEach((input, index) => change(input, index ? "900" : "1.000"));
  fireEvent.click(await button("Lưu nháp"));
  await waitFor(() =>
    expect(recorded).toEqual({
      date: draft.date,
      description: draft.description,
      lines: draft.lines,
    }),
  );
});
