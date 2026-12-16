import { Link, NavLink, useLocation, useNavigate } from "react-router-dom";
import { roles, denied, type Role } from "@/entities/account";
import { LOGIN_PATH, useAuth } from "@/features/auth";
import { Accounts } from "@/features/accounts";
import { Company } from "@/features/company";
import { Periods } from "@/features/periods";
import { Audit } from "@/features/audit";
import { Vouchers } from "@/features/vouchers";
import { useAction } from "@/shared/api";
import { localTime } from "@/shared/lib";
import { Brand, Notice } from "@/shared/ui";

const sections = [
  { path: "/", label: "Tổng quan", icon: "M3 10 12 3l9 7v11h-7v-7h-4v7H3Z" },
  {
    path: "/vouchers",
    label: "Chứng từ",
    description: "Xem số tiền ghi Nợ và ghi Có theo từng kỳ.",
    icon: "M5 3h14v18H5zM9 8h6m-6 4h6m-6 4h4",
    allow: (role: Role) => role !== "ADMIN",
  },
  {
    path: "/periods",
    label: "Kỳ kế toán",
    description: "Kiểm tra trạng thái từng tháng trong năm tài chính.",
    icon: "M3 6h18v15H3ZM7 3v6m10-6v6m-14 2h18",
  },
  {
    path: "/company",
    label: "Hồ sơ công ty",
    description: "Thông tin pháp lý và ngày bắt đầu năm tài chính.",
    icon: "M3 21h18M5 21V4h10v17m0-11h5v11M9 8h2m-2 4h2m-2 4h2",
  },
  {
    path: "/accounts",
    label: "Người dùng",
    description: "Quản lý tài khoản, mật khẩu và vai trò.",
    icon: "M15 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0ZM3 21a8 7 0 0 1 16 0m1-12v6m-3-3h6",
    allow: (role: Role) => role === "ADMIN",
  },
  {
    path: "/audit-records",
    label: "Nhật ký hoạt động",
    description: "Đối chiếu thao tác và thời điểm ghi nhận.",
    icon: "M4 7a9 9 0 1 1-1 9M4 2v6h6m2 0v5l4 2",
    allow: (role: Role) => role === "CHIEF_ACCOUNTANT",
  },
];

function Icon({ path }: { path: string }) {
  return (
    <svg
      aria-hidden="true"
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <path d={path} />
    </svg>
  );
}

function Overview({ role }: { role: Role }) {
  return (
    <div className="tiles">
      {sections
        .slice(1)
        .filter((s) => !s.allow || s.allow(role))
        .map((s) => (
          <Link key={s.path} to={s.path} className="panel tile">
            <div className="bar">
              <span className="symbol">
                <Icon path={s.icon} />
              </span>
              <span aria-hidden="true">↗</span>
            </div>
            <h2>{s.label}</h2>
            <p>{s.description}</p>
          </Link>
        ))}
    </div>
  );
}

export function HomePage() {
  const { user, signOut, refresh } = useAuth();
  const logout = useAction();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  if (!user) return null;
  const { role } = user;
  const current = sections.find((s) => s.path === pathname) ?? sections[0]!;
  const content: Record<string, React.ReactNode> = {
    "/": <Overview role={role} />,
    "/accounts": <Accounts email={user.email} refresh={refresh} />,
    "/company": <Company role={role} />,
    "/periods": <Periods role={role} />,
    "/vouchers": <Vouchers editable={role === "ACCOUNTANT" || role === "CHIEF_ACCOUNTANT"} />,
    "/audit-records": <Audit />,
  };
  return (
    <div className="shell">
      <aside>
        <Brand />
        <nav>
          {sections
            .filter((s) => !s.allow || s.allow(role))
            .map((s) => (
              <NavLink end key={s.path} to={s.path}>
                <Icon path={s.icon} />
                {s.label}
              </NavLink>
            ))}
        </nav>
        <div className="identity">
          <strong data-testid="current-user-name">{user.displayName}</strong>
          <small>{user.email}</small>
          <span>{roles[role]}</span>
          <button
            className="secondary"
            disabled={logout.pending}
            onClick={() =>
              logout.run(async () => {
                await signOut();
                navigate(LOGIN_PATH, { replace: true });
              })
            }
          >
            Đăng xuất
          </button>
          <Notice error={logout.error} />
        </div>
      </aside>
      <main className="workspace">
        <header>
          <small>KẾ TOÁN DOANH NGHIỆP</small>
          <span>{localTime(new Date()).slice(0, 10)} · VND</span>
        </header>
        <section className="content" key={pathname}>
          <h1>{current.label}</h1>
          {current.allow && !current.allow(role) ? <Notice error={denied} /> : content[pathname]}
        </section>
      </main>
    </div>
  );
}
