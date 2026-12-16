import { useState } from "react";
import { roles, type Account } from "@/entities/account";
import { http, useAction, useQuery } from "@/shared/api";
import { Dialog, Actions, Notice } from "@/shared/ui";

type Intent = { kind: "create" } | { kind: "reset" | "role" | "toggle"; account: Account };
type Credential = { email: string; token: string };
const labels = {
  create: "Thêm người dùng",
  reset: "Đặt lại mật khẩu",
  role: "Đổi vai trò",
  toggle: "Đổi trạng thái",
};

function Editor({
  intent,
  close,
  done,
}: {
  intent: Intent;
  close: () => void;
  done: (result?: Credential) => void;
}) {
  const action = useAction();
  const account = intent.kind === "create" ? undefined : intent.account;
  const toggle = intent.kind === "toggle";
  const reset = intent.kind === "reset";
  const title = toggle ? (account?.enabled ? "Vô hiệu hóa" : "Kích hoạt") : labels[intent.kind];
  return (
    <Dialog title={title} onClose={close} busy={action.pending}>
      <form
        className="stack"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          const fields = Object.fromEntries(new FormData(event.currentTarget));
          void action.run(async () => {
            if (!account || reset) {
              const result = account
                ? await http.post<Credential>("/accounts/" + account.id + "/reset")
                : await http.post<Credential>("/accounts", fields);
              done({
                email: account?.email ?? String(fields.email),
                token: result.data.token,
              });
            } else {
              await http.patch(
                "/accounts/" + account.id,
                toggle ? { enabled: !account.enabled } : { role: fields.role },
              );
              done();
            }
          });
        }}
      >
        {account ? (
          <strong>{account.email}</strong>
        ) : (
          <>
            <label>
              Họ và tên
              <input name="displayName" />
            </label>
            <label>
              Email
              <input name="email" type="email" />
            </label>
          </>
        )}
        {(intent.kind === "role" || !account) && (
          <label>
            Vai trò
            <select name="role" defaultValue={account?.role ?? "ACCOUNTANT"}>
              {Object.entries(roles).map(([role, label]) => (
                <option key={role} value={role}>
                  {label}
                </option>
              ))}
            </select>
          </label>
        )}
        {reset && (
          <p>Mật khẩu và mã cũ sẽ hết hiệu lực ngay. Tất cả phiên đăng nhập sẽ kết thúc.</p>
        )}
        {toggle && account?.enabled && (
          <p>Mọi phiên đăng nhập sẽ kết thúc và chủ tài khoản sẽ không thể đăng nhập.</p>
        )}
        <Notice error={action.error} />
        <Actions
          submit={title}
          cancel={close}
          busy={action.pending}
          danger={reset || (toggle && account?.enabled)}
        />
      </form>
    </Dialog>
  );
}

export function Accounts({ email, refresh }: { email: string; refresh: () => Promise<void> }) {
  const users = useQuery<Account[]>("/accounts");
  const [intent, setIntent] = useState<Intent>();
  const [issued, setIssued] = useState<Credential>();
  function reload(address?: string) {
    if (address === email) void refresh();
    else users.reload();
  }
  function dismiss() {
    setIssued(undefined);
    reload(issued?.email);
  }
  return (
    <>
      <div className="bar">
        <p>Phân quyền và trạng thái tài khoản</p>
        <button onClick={() => setIntent({ kind: "create" })}>Thêm người dùng</button>
      </div>
      <Notice {...users} />
      {users.data && (
        <div className="panel scroll">
          <table>
            <thead>
              <tr>
                <th>Họ và tên</th>
                <th>Vai trò</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {users.data.map((a) => (
                <tr key={a.id}>
                  <td>
                    <strong>{a.displayName}</strong>
                    <small>{a.email}</small>
                  </td>
                  <td>{roles[a.role]}</td>
                  <td>
                    <span className={a.enabled ? "badge active" : "badge"}>
                      {a.enabled ? "Đang hoạt động" : "Đã vô hiệu hóa"}
                    </span>
                  </td>
                  <td>
                    <div className="inline">
                      <button
                        className="link"
                        onClick={() => setIntent({ kind: "role", account: a })}
                      >
                        Đổi vai trò
                      </button>
                      <button
                        className="link"
                        onClick={() => setIntent({ kind: "toggle", account: a })}
                      >
                        {a.enabled ? "Vô hiệu hóa" : "Kích hoạt"}
                      </button>
                      {a.enabled && (
                        <button
                          className="link"
                          onClick={() => setIntent({ kind: "reset", account: a })}
                        >
                          Đặt lại mật khẩu
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {intent && (
        <Editor
          intent={intent}
          close={() => setIntent(undefined)}
          done={(credential) => {
            setIntent(undefined);
            if (credential) setIssued(credential);
            else reload(intent.kind === "create" ? undefined : intent.account.email);
          }}
        />
      )}
      {issued && (
        <Dialog title="Mã thiết lập mật khẩu" onClose={dismiss}>
          <p>
            Chỉ hiển thị một lần. Chuyển mã này qua kênh bảo mật cho {issued.email}. Mã có hiệu lực
            trong 24 giờ.
          </p>
          <code>{issued.token}</code>
          <button onClick={dismiss}>Đã lưu mã</button>
        </Dialog>
      )}
    </>
  );
}
