import { useState } from "react";
import { denied, type Role } from "@/entities/account";
import { http, useAction, useQuery } from "@/shared/api";
import { Actions, Notice } from "@/shared/ui";

interface Profile {
  name: string;
  taxCode: string;
  address: string;
  fiscalYearStart: string;
  logo: string | null;
}

function editDate(value?: string) {
  return value ? value.split("-").reverse().join("/") : "";
}

function ProfileEditor({
  profile,
  cancel,
  saved,
}: {
  profile?: Profile;
  cancel: () => void;
  saved: () => void;
}) {
  const action = useAction();
  const [logo, setLogo] = useState(profile?.logo ?? null);
  const [loading, setLoading] = useState(false);
  const [fileError, setFileError] = useState("");
  function select(file?: File) {
    setFileError("");
    if (!file) return;
    if (file.size > 5 * 1024 ** 2) return setFileError("Dung lượng biểu trưng tối đa là 5 MB.");
    if (!["image/png", "image/jpeg", "image/bmp", "image/gif"].includes(file.type))
      return setFileError("Chọn tệp PNG, JPEG, BMP hoặc GIF.");
    const reader = new FileReader();
    setLoading(true);
    reader.onload = () => setLogo(String(reader.result));
    reader.onerror = () => setFileError("Không đọc được ảnh. Vui lòng chọn tệp khác.");
    reader.onloadend = () => setLoading(false);
    reader.readAsDataURL(file);
  }
  return (
    <form
      className="panel padded stack"
      noValidate
      onSubmit={(event) => {
        event.preventDefault();
        const fields = Object.fromEntries(new FormData(event.currentTarget));
        if (fileError || loading) return;
        void action.run(async () => {
          await http.put("/company", { ...fields, logo });
          saved();
        });
      }}
    >
      <label>
        Tên công ty
        <input name="name" defaultValue={profile?.name} />
      </label>
      <div className="pair">
        <label>
          Mã số thuế
          <input name="taxCode" defaultValue={profile?.taxCode} />
          <small>10 chữ số, có thể kèm mã đơn vị từ 001 đến 999.</small>
        </label>
        <label>
          Ngày bắt đầu năm tài chính
          <select name="fiscalYearStart" defaultValue={profile?.fiscalYearStart ?? ""}>
            <option value="">Chọn ngày</option>
            {Array.from({ length: 12 }, (_, i) => String(i + 1).padStart(2, "0") + "-01").map(
              (value) => (
                <option key={value} value={value}>
                  {editDate(value)}
                </option>
              ),
            )}
          </select>
        </label>
      </div>
      <label>
        Địa chỉ
        <input name="address" defaultValue={profile?.address} />
      </label>
      <label>
        Biểu trưng · Tối đa 5 MB
        <input
          type="file"
          disabled={loading}
          accept="image/png,image/jpeg,image/gif,image/bmp"
          onChange={(event) => select(event.target.files?.[0])}
        />
      </label>
      {logo && (
        <div className="inline">
          <img className="logo" src={logo} alt="Biểu trưng" />
          <button type="button" className="link" disabled={loading} onClick={() => setLogo(null)}>
            Gỡ ảnh
          </button>
        </div>
      )}
      <Notice error={fileError || action.error} />
      <Actions cancel={cancel} submit="Lưu hồ sơ" busy={loading || action.pending} />
    </form>
  );
}

export function Company({ role }: { role: Role }) {
  const query = useQuery<Profile | null>("/company");
  const [editing, setEditing] = useState(false);
  const [error, setError] = useState("");
  const company = query.data || undefined;
  if (query.error || query.pending) return <Notice {...query} />;
  if (editing)
    return (
      <ProfileEditor
        profile={company}
        cancel={() => setEditing(false)}
        saved={() => {
          setEditing(false);
          query.reload();
        }}
      />
    );
  return (
    <div className="panel padded stack">
      <div className="bar">
        <h2>{company?.name || "Chưa thiết lập"}</h2>
        <button
          onClick={() =>
            role === "ADMIN" || role === "CHIEF_ACCOUNTANT" ? setEditing(true) : setError(denied)
          }
        >
          Chỉnh sửa
        </button>
      </div>
      <Notice error={error} />
      <dl>
        <dt>Biểu trưng</dt>
        <dd>
          {company?.logo ? <img className="logo" src={company.logo} alt="Biểu trưng" /> : "—"}
        </dd>
        <dt>Mã số thuế</dt>
        <dd>{company?.taxCode ?? "—"}</dd>
        <dt>Địa chỉ</dt>
        <dd>{company?.address ?? "—"}</dd>
        <dt>Ngày bắt đầu năm tài chính</dt>
        <dd>{editDate(company?.fiscalYearStart) || "—"}</dd>
      </dl>
    </div>
  );
}
