import { isAxiosError } from "axios";
import { useEffect, useState, useRef } from "react";
import { http } from "./http";

export function errorText(error: unknown) {
  if (!isAxiosError(error)) throw error;
  const message = error.response?.data?.message;
  return typeof message === "string" && message
    ? message
    : "Không thể kết nối với máy chủ. Vui lòng thử lại.";
}

export function useQuery<T>(url: string | null) {
  const [revision, refresh] = useState(0);
  const [result, setResult] = useState<{
    url: string;
    revision: number;
    data?: T;
    error?: string;
  }>();
  useEffect(() => {
    if (!url) return;
    const controller = new AbortController();
    http.get<T>(url, { signal: controller.signal }).then(
      ({ data }) => {
        if (!controller.signal.aborted) setResult({ url, revision, data });
      },
      (error) => {
        if (!controller.signal.aborted) setResult({ url, revision, error: errorText(error) });
      },
    );
    return () => controller.abort();
  }, [url, revision]);
  const current = result && result.url === url && result.revision === revision ? result : undefined;
  return {
    data: current?.data,
    error: current?.error,
    pending: !!url && !current,
    reload: () => refresh((v) => v + 1),
  };
}

export function useAction() {
  const [pending, setPending] = useState(false);
  const [error, fail] = useState("");
  const lock = useRef(false);
  async function run(work: () => Promise<void>) {
    if (lock.current) return;
    lock.current = true;
    setPending(true);
    fail("");
    try {
      await work();
    } catch (error) {
      fail(errorText(error));
    } finally {
      lock.current = false;
      setPending(false);
    }
  }
  return { run, pending, error, fail };
}
