import { useState } from "react";
import type { Role } from "@/entities/account";
import { usePeriods, range, type Period } from "@/entities/period";
import { http, useAction } from "@/shared/api";
import { dateText, localTime } from "@/shared/lib";
import { Actions, Dialog, Notice } from "@/shared/ui";

function NewYear({ cancel, saved }: { cancel: () => void; saved: (year: number) => void }) {
  const action = useAction();
  return (
    <Dialog title="Tạo năm tài chính" onClose={cancel} busy={action.pending}>
      <form
        className="stack"
        onSubmit={(event) => {
          event.preventDefault();
          const value = String(new FormData(event.currentTarget).get("year"));
          if (!/^\d{4}$/.test(value)) return action.fail("Nhập năm bắt đầu gồm 4 chữ số.");
          void action.run(async () => {
            await http.post("/fiscal-years", { year: Number(value) });
            saved(Number(value));
          });
        }}
      >
        <p>Hệ thống sẽ tạo 12 kỳ kế toán theo ngày bắt đầu trong hồ sơ công ty.</p>
        <label>
          Năm bắt đầu
          <input
            name="year"
            inputMode="numeric"
            defaultValue={localTime(new Date()).slice(6, 10)}
          />
        </label>
        <Notice error={action.error} />
        <Actions busy={action.pending} cancel={cancel} submit="Tạo 12 kỳ" />
      </form>
    </Dialog>
  );
}

function Closed({ period }: { period: Period }) {
  return (
    <details>
      <summary>Chi tiết khóa sổ</summary>
      <strong>{period.closedBy}</strong>
      {period.closedAt && <small>{localTime(period.closedAt)}</small>}
      <code>{period.hashDigest}</code>
    </details>
  );
}

export function Periods({ role }: { role: Role }) {
  const periods = usePeriods();
  const action = useAction();
  const [creating, setCreating] = useState(false);
  const [selected, setSelected] = useState<number>();
  const [checked, setChecked] = useState<Period>();
  const years = Array.from(new Set(periods.data?.map((p) => p.year))).sort((a, b) => b - a);
  const year = selected ?? years[0];
  const months = periods.data?.filter((p) => p.year === year) ?? [];
  function check(period: Period) {
    void action.run(async () => {
      await http.post("/periods/" + period.id + "/check");
      setChecked(period);
    });
  }
  function close(period: Period) {
    void action.run(async () => {
      try {
        await http.post("/periods/" + period.id + "/close", {
          confirmed: true,
        });
        periods.reload();
      } finally {
        setChecked(undefined);
      }
    });
  }
  return (
    <>
      <div className="bar">
        {years.length ? (
          <label className="inline">
            Năm tài chính
            <select
              value={year}
              disabled={action.pending}
              onChange={(event) => {
                setSelected(Number(event.target.value));
                action.fail("");
              }}
            >
              {years.map((y) => (
                <option key={y}>{y}</option>
              ))}
            </select>
          </label>
        ) : (
          <span />
        )}
        {role === "CHIEF_ACCOUNTANT" && (
          <button disabled={action.pending} onClick={() => setCreating(true)}>
            Tạo năm tài chính
          </button>
        )}
      </div>
      <Notice {...periods} />
      <Notice error={action.error} />
      {periods.data?.length === 0 && <p className="empty">Chưa có năm tài chính.</p>}
      {!!months.length && (
        <div className="panel scroll">
          <table>
            <thead>
              <tr>
                <th>Kỳ</th>
                <th>Ngày bắt đầu</th>
                <th>Ngày kết thúc</th>
                <th>Trạng thái</th>
                <th>Khóa sổ</th>
              </tr>
            </thead>
            <tbody>
              {months.map((p, i) => (
                <tr key={p.id}>
                  <td>
                    <strong>{String(i + 1).padStart(2, "0")}</strong>
                  </td>
                  <td>{dateText(p.startDate)}</td>
                  <td>{dateText(p.endDate)}</td>
                  <td>
                    <span className={p.status === "Open" ? "badge active" : "badge"}>
                      {p.status}
                    </span>
                  </td>
                  <td>
                    {p.status === "Closed" ? (
                      <Closed period={p} />
                    ) : (
                      <button disabled={action.pending} className="link" onClick={() => check(p)}>
                        Khóa sổ
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {creating && (
        <NewYear
          cancel={() => setCreating(false)}
          saved={(value) => {
            setCreating(false);
            setSelected(value);
            action.fail("");
            periods.reload();
          }}
        />
      )}
      {checked && (
        <Dialog
          title="Xác nhận khóa sổ"
          busy={action.pending}
          onClose={() => setChecked(undefined)}
        >
          <form
            className="stack"
            onSubmit={(event) => {
              event.preventDefault();
              close(checked);
            }}
          >
            <strong>{range(checked)}</strong>
            <p>Sau khi khóa sổ, bạn không thể mở lại kỳ này hoặc thay đổi chứng từ trong kỳ.</p>
            <Actions
              danger
              cancel={() => setChecked(undefined)}
              busy={action.pending}
              submit="Xác nhận khóa sổ"
            />
          </form>
        </Dialog>
      )}
    </>
  );
}
