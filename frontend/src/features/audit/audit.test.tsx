import { http, HttpResponse } from "msw";
import { render, screen, fireEvent, within } from "@testing-library/react";
import { beforeAll, afterEach, afterAll, it, expect } from "vitest";
import { server } from "@/test/server";
import { Audit } from "./index";

const entry = {
  id: 2,
  operator: { displayName: "Nguyễn An" },
  actionText: "Tạo chứng từ",
  objectText: "VC001",
  occurredAt: "2026-12-15T02:05:00Z",
};
const path = "*/api/audit-records";
beforeAll(() => server.listen({ onUnhandledFrame: "error" }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());

it("test_renders_read_only_columns_when_audit_records_exist", async () => {
  server.use(http.get(path, () => HttpResponse.json({ items: [entry], nextAfter: null })));
  render(<Audit />);
  const table = await screen.findByRole("table");
  expect(
    within(table)
      .getAllByRole("cell")
      .map((c) => c.textContent),
  ).toEqual(["15/12/2026 09:05", "Nguyễn An", "Tạo chứng từ", "VC001"]);
  expect(within(table).queryByRole("button")).toBeNull();
  expect(within(table).queryByRole("link")).toBeNull();
});

it("test_uses_cursor_when_requesting_second_page", async () => {
  server.use(
    http.get(path, ({ request }) => {
      const after = new URL(request.url).searchParams.get("after");
      return HttpResponse.json(
        after === "c=2"
          ? { items: [{ ...entry, objectText: "VC000" }], nextAfter: null }
          : { items: [entry], nextAfter: "c=2" },
      );
    }),
  );
  render(<Audit />);
  fireEvent.click(await screen.findByRole("button", { name: "Trang sau" }));
  expect(await screen.findByText("VC000")).toBeVisible();
  expect(screen.getByRole("button", { name: "Trang sau" })).toBeDisabled();
});

it("test_shows_no_records_when_empty", async () => {
  server.use(http.get(path, () => HttpResponse.json({ items: [], nextAfter: null })));
  render(<Audit />);
  expect(await screen.findByText("Chưa có hoạt động nào.")).toBeVisible();
});

it("test_reports_server_message_when_access_denied", async () => {
  const message = "Bạn không có quyền xem nhật ký.";
  server.use(http.get(path, () => HttpResponse.json({ message }, { status: 403 })));
  render(<Audit />);
  expect(await screen.findByRole("alert")).toHaveTextContent(message);
});
