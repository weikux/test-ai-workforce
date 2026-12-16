import { Link, useLocation, useNavigate } from "react-router-dom";
import { LoginForm, resolveRedirectTarget, type LoginRedirectState } from "@/features/auth";
import { http, useAction } from "@/shared/api";
import { Brand, Notice } from "@/shared/ui";

function SetPassword() {
  const request = useAction();
  const navigate = useNavigate();
  return (
    <form
      className="stack"
      noValidate
      onSubmit={(event) => {
        event.preventDefault();
        const data = Object.fromEntries(new FormData(event.currentTarget));
        void request.run(async () => {
          await http.post("/auth/set-password", data);
          navigate("/login", { state: { passwordSet: true }, replace: true });
        });
      }}
    >
      <p>Nhập mã dùng một lần do quản trị viên cung cấp trong vòng 24 giờ.</p>
      <label>
        Email
        <input name="email" autoComplete="username" type="email" />
      </label>
      <label>
        Mã thiết lập
        <input type="password" name="token" autoComplete="one-time-code" />
      </label>
      <label>
        Mật khẩu mới
        <input type="password" name="password" autoComplete="new-password" />
        <small>8–64 ký tự, gồm chữ hoa, chữ thường và số, không dùng khoảng trắng.</small>
      </label>
      <Notice error={request.error} />
      <button disabled={request.pending}>Lưu mật khẩu</button>
      <Link to="/login">Quay lại đăng nhập</Link>
    </form>
  );
}

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const state = location.state as (LoginRedirectState & { passwordSet?: boolean }) | null;
  const setup = location.pathname === "/set-password";
  return (
    <main className="access">
      <section className="entry stack">
        <Brand />
        <h1>{setup ? "Thiết lập mật khẩu" : "Đăng nhập"}</h1>
        {state?.reason === "expired" && (
          <Notice error="Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại." />
        )}
        {state?.passwordSet && <p role="status">Đã lưu mật khẩu mới. Hãy đăng nhập để tiếp tục.</p>}
        {setup ? (
          <SetPassword />
        ) : (
          <>
            <LoginForm
              onSuccess={() => navigate(resolveRedirectTarget(state?.from), { replace: true })}
            />
            <Link to="/set-password">Quên mật khẩu hoặc có mã thiết lập?</Link>
          </>
        )}
      </section>
      <div aria-hidden="true" className="art">
        <span>
          Quản lý sổ sách
          <br />
          doanh nghiệp
        </span>
        <i />
        <i />
        <i />
      </div>
    </main>
  );
}
