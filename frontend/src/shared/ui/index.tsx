import { useEffect, useId, useRef, type ReactNode } from "react";

export function Brand() {
  return (
    <div className="brand">
      <img src="/favicon.svg" width="38" height="38" alt="" />
      Sổ Việt
    </div>
  );
}

export function Notice({
  error,
  pending,
  reload,
}: {
  error?: string;
  pending?: boolean;
  reload?: () => void;
}) {
  if (error)
    return (
      <div className="alert" role="alert">
        {error}{" "}
        {reload && (
          <button className="link" onClick={reload}>
            Thử lại
          </button>
        )}
      </div>
    );
  if (pending) return <p role="status">Đang tải…</p>;
  return null;
}

interface DialogProps {
  title: string;
  children: ReactNode;
  onClose: () => void;
  busy?: boolean;
}

export function Dialog({ title, children, onClose, busy }: DialogProps) {
  const ref = useRef<HTMLDialogElement>(null);
  const id = useId();
  useEffect(() => {
    const el = ref.current!;
    el.showModal();
    return () => el.close();
  }, []);
  return (
    <dialog
      ref={ref}
      aria-labelledby={id}
      onCancel={(event) => {
        event.preventDefault();
        if (!busy) onClose();
      }}
    >
      <header className="bar">
        <h2 id={id}>{title}</h2>
        <button
          type="button"
          className="link cross"
          aria-label="Đóng"
          disabled={busy}
          onClick={onClose}
        >
          ×
        </button>
      </header>
      {children}
    </dialog>
  );
}

export function Actions({
  cancel,
  busy,
  submit,
  danger,
}: {
  cancel: () => void;
  busy: boolean;
  submit: string;
  danger?: boolean;
}) {
  return (
    <footer className="actions">
      <button type="button" className="secondary" disabled={busy} onClick={cancel}>
        Hủy
      </button>
      <button disabled={busy} type="submit" className={danger ? "danger" : ""}>
        {submit}
      </button>
    </footer>
  );
}
