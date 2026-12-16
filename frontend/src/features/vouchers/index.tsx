import { useState } from "react";
import { usePeriods, range, type Period } from "@/entities/period";
import { http, useAction, useQuery } from "@/shared/api";
import { dateText, localTime, money, isoDate } from "@/shared/lib";
import { Notice, Dialog, Actions } from "@/shared/ui";
import { Editor, Totals } from "./Editor";
import { type Voucher, total } from "./model";

function Status({ voucher }: { voucher: Voucher }) {
  return voucher.status === "Posted" ? (
    <span className="badge active">Đã ghi sổ</span>
  ) : (
    <span className="badge warn">Bản nháp</span>
  );
}

function Detail({
  voucher,
  editable,
  onEdit,
  posted,
}: {
  voucher: Voucher;
  editable: boolean;
  onEdit: () => void;
  posted: (v: Voucher) => void;
}) {
  const action = useAction();
  const [confirm, setConfirm] = useState(false);
  function post() {
    void action.run(async () => {
      try {
        const result = await http.post<Voucher>("/vouchers/" + voucher.number + "/post");
        posted(result.data);
      } finally {
        setConfirm(false);
      }
    });
  }
  return (
    <article className="panel padded stack">
      <header className="bar">
        <h2>{voucher.number}</h2>
        <Status voucher={voucher} />
      </header>
      <p>
        {dateText(voucher.date)} · {voucher.description}
      </p>
      <div className="scroll">
        <table>
          <thead>
            <tr>
              <th>Tài khoản</th>
              <th className="number">Nợ (₫)</th>
              <th className="number">Có (₫)</th>
            </tr>
          </thead>
          <tbody>
            {voucher.lines.map((line, i) => (
              <tr key={i}>
                <td>{line.account}</td>
                <td className="number">{line.side === "DEBIT" ? money(line.amount) : "—"}</td>
                <td className="number">{line.side === "CREDIT" ? money(line.amount) : "—"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Totals lines={voucher.lines} />
      <small>
        Người tạo · {voucher.createdBy} · {localTime(voucher.createdAt)}
      </small>
      {voucher.postedAt && (
        <small>
          Người ghi sổ · {voucher.postedBy} · {localTime(voucher.postedAt)}
        </small>
      )}
      <Notice error={action.error} />
      {editable && voucher.status === "Draft" && (
        <footer className="actions">
          <button className="secondary" onClick={onEdit}>
            Sửa bản nháp
          </button>
          <button onClick={() => setConfirm(true)}>Ghi sổ</button>
        </footer>
      )}
      {confirm && (
        <Dialog title="Xác nhận ghi sổ" onClose={() => setConfirm(false)} busy={action.pending}>
          <form
            className="stack"
            onSubmit={(event) => {
              event.preventDefault();
              post();
            }}
          >
            <p>Chứng từ {voucher.number} sẽ không thể sửa sau khi ghi sổ.</p>
            <Totals lines={voucher.lines} />
            <Actions
              submit="Xác nhận ghi sổ"
              busy={action.pending}
              cancel={() => setConfirm(false)}
            />
          </form>
        </Dialog>
      )}
    </article>
  );
}

function List({ period, onSelect }: { period: Period; onSelect: (n: string) => void }) {
  const query = useQuery<Voucher[]>("/vouchers?periodId=" + period.id);
  if (!query.data) return <Notice {...query} />;
  if (!query.data.length) return <p className="empty">Không có chứng từ trong kỳ này.</p>;
  return (
    <div className="panel scroll">
      <table>
        <thead>
          <tr>
            <th>Số chứng từ</th>
            <th>Ngày</th>
            <th>Diễn giải</th>
            <th>Trạng thái</th>
            <th className="number">Tổng Nợ (₫)</th>
          </tr>
        </thead>
        <tbody>
          {query.data.map((v) => (
            <tr key={v.number}>
              <td>
                <button className="link" onClick={() => onSelect(v.number)}>
                  {v.number}
                </button>
              </td>
              <td>{dateText(v.date)}</td>
              <td>{v.description}</td>
              <td>
                <Status voucher={v} />
              </td>
              <td className="number">{money(total(v.lines, "DEBIT"))}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function Vouchers({ editable }: { editable: boolean }) {
  const periods = usePeriods();
  const [selected, select] = useState<number>();
  const [number, open] = useState<string>();
  const [editing, setEditing] = useState(false);
  const detail = useQuery<Voucher>(number ? "/vouchers/" + encodeURIComponent(number) : null);
  const today = isoDate(localTime(new Date()).slice(0, 10))!;
  const list = periods.data ?? [];
  const period =
    list.find((p) => (selected ? p.id === selected : p.startDate <= today && p.endDate >= today)) ??
    list[0];
  function show(v: Voucher) {
    setEditing(false);
    select(list.find((p) => p.startDate <= v.date && p.endDate >= v.date)?.id);
    open(v.number);
    detail.reload();
  }
  return (
    <>
      <Notice {...periods} />
      {number ? (
        <>
          <button className="link back" onClick={() => open(undefined)}>
            ← Danh sách chứng từ
          </button>
          <Notice {...detail} />
          {detail.data && (
            <Detail
              key={number}
              voucher={detail.data}
              editable={editable}
              onEdit={() => setEditing(true)}
              posted={show}
            />
          )}
        </>
      ) : (
        <>
          <div className="bar">
            {period ? (
              <label className="inline">
                Kỳ kế toán
                <select value={period.id} onChange={(event) => select(Number(event.target.value))}>
                  {list.map((p) => (
                    <option key={p.id} value={p.id}>
                      {range(p)} · {p.status}
                    </option>
                  ))}
                </select>
              </label>
            ) : (
              <span />
            )}
            {editable && <button onClick={() => setEditing(true)}>Tạo chứng từ</button>}
          </div>
          {period ? (
            <List period={period} onSelect={open} />
          ) : (
            periods.data && <p className="empty">Chưa có kỳ kế toán.</p>
          )}
        </>
      )}
      {editing && (
        <Editor
          voucher={detail.data}
          close={() => setEditing(false)}
          saved={show}
          initialDate={
            period && !(period.startDate <= today && today <= period.endDate)
              ? period.startDate
              : today
          }
        />
      )}
    </>
  );
}
