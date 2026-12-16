import { useState } from "react";
import { useQuery } from "@/shared/api";
import { localTime } from "@/shared/lib";
import { Notice } from "@/shared/ui";

interface Log {
  id: number;
  occurredAt: string;
  operator: { displayName: string };
  actionText: string;
  objectText: string;
}

export function Audit() {
  const [history, setHistory] = useState<string[]>([]);
  const after = history[history.length - 1];
  const query = useQuery<{ items: Log[]; nextAfter: string | null }>(
    "/audit-records" + (after ? "?after=" + encodeURIComponent(after) : ""),
  );
  const logs = query.data;
  if (!logs) return <Notice {...query} />;
  if (!logs.items.length) return <p className="empty">Chưa có hoạt động nào.</p>;
  return (
    <div className="panel">
      <div className="scroll">
        <table>
          <thead>
            <tr>
              <th>Thời gian · Hà Nội</th>
              <th>Người thực hiện</th>
              <th>Thao tác</th>
              <th>Đối tượng</th>
            </tr>
          </thead>
          <tbody>
            {logs.items.map((item) => (
              <tr key={item.id} data-record-id={item.id}>
                <td>{localTime(item.occurredAt)}</td>
                <td>{item.operator.displayName}</td>
                <td>{item.actionText}</td>
                <td>{item.objectText}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <footer className="bar padded">
        <span>Trang {history.length + 1}</span>
        <div className="inline">
          <button
            className="secondary"
            disabled={!history.length}
            onClick={() => setHistory(history.slice(0, -1))}
          >
            Trang trước
          </button>
          <button
            className="secondary"
            disabled={!logs.nextAfter}
            onClick={() => logs.nextAfter && setHistory([...history, logs.nextAfter])}
          >
            Trang sau
          </button>
        </div>
      </footer>
    </div>
  );
}
