import { useState } from "react";
import { http, useAction } from "@/shared/api";
import { dateText, isoDate, money, parseMoney } from "@/shared/lib";
import { Actions, Dialog, Notice } from "@/shared/ui";
import { type Entry, type Voucher, draft, total } from "./model";

export function Totals({ lines }: { lines: Entry[] }) {
  const debit = total(lines, "DEBIT");
  const credit = total(lines, "CREDIT");
  return (
    <div className="bar totals">
      <span>
        Nợ <strong>{money(debit)}</strong>
      </span>
      <span>
        Có <strong>{money(credit)}</strong>
      </span>
      <span className={debit === credit ? "badge active" : "badge warn"}>
        Chênh lệch {money(debit - credit)} ₫
      </span>
    </div>
  );
}

interface EditorProps {
  voucher?: Voucher;
  initialDate: string;
  close: () => void;
  saved: (voucher: Voucher) => void;
}

export function Editor({ voucher, initialDate, close, saved }: EditorProps) {
  const action = useAction();
  const [lines, setLines] = useState(
    () =>
      voucher?.lines.map((line) => ({
        ...line,
        amount: money(line.amount),
      })) ?? [draft("DEBIT"), draft("CREDIT")],
  );
  function update(index: number, value: Partial<Entry>) {
    setLines(lines.map((line, i) => (index === i ? { ...line, ...value } : line)));
  }
  function save(form: FormData) {
    const date = isoDate(String(form.get("date")));
    if (!date) return action.fail("Ngày chứng từ không hợp lệ. Nhập theo định dạng dd/mm/yyyy.");
    const entries = lines.map((line) => ({
      ...line,
      amount: parseMoney(line.amount),
    }));
    if (entries.some((entry) => !entry.amount))
      return action.fail("Số tiền phải là số nguyên dương, ví dụ 1.000.000.");
    const data = { date, description: form.get("description"), lines: entries };
    void action.run(async () => {
      const result = voucher
        ? await http.put<Voucher>("/vouchers/" + voucher.number, data)
        : await http.post<Voucher>("/vouchers", data);
      saved(result.data);
    });
  }
  return (
    <Dialog
      title={voucher ? "Sửa " + voucher.number : "Tạo chứng từ"}
      onClose={close}
      busy={action.pending}
    >
      <form
        className="stack"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          save(new FormData(event.currentTarget));
        }}
      >
        <div className="pair">
          <label>
            Ngày chứng từ
            <input
              name="date"
              placeholder="dd/mm/yyyy"
              defaultValue={dateText(voucher?.date ?? initialDate)}
            />
          </label>
          <label>
            Diễn giải
            <input name="description" defaultValue={voucher?.description} />
          </label>
        </div>
        <div className="lines">
          {lines.map((line, i) => (
            <div className="line" key={i}>
              <label>
                Tài khoản
                <input
                  value={line.account}
                  onChange={(event) => update(i, { account: event.target.value })}
                />
              </label>
              <label>
                Bên
                <select
                  value={line.side}
                  onChange={(event) => update(i, { side: event.target.value as Entry["side"] })}
                >
                  <option value="DEBIT">Nợ</option>
                  <option value="CREDIT">Có</option>
                </select>
              </label>
              <label>
                Số tiền (₫)
                <input
                  inputMode="numeric"
                  value={line.amount}
                  onChange={(event) => update(i, { amount: event.target.value })}
                />
              </label>
              <button
                type="button"
                className="link cross"
                disabled={lines.length === 1}
                aria-label={"Bỏ dòng " + (i + 1)}
                onClick={() => setLines(lines.filter((_, j) => j !== i))}
              >
                ×
              </button>
            </div>
          ))}
          <button
            type="button"
            className="link"
            onClick={() => setLines([...lines, draft("DEBIT")])}
          >
            + Thêm dòng
          </button>
        </div>
        <Totals lines={lines} />
        <Notice error={action.error} />
        <Actions cancel={close} busy={action.pending} submit="Lưu nháp" />
      </form>
    </Dialog>
  );
}
