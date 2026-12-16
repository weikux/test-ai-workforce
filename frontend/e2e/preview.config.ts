import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import path from "node:path";
import { defineConfig } from "vite";
import { backendPort } from "./environment";

function temporaryCertificate() {
  const folder = mkdtempSync(path.join(tmpdir(), "so-viet-tls-"));
  try {
    execFileSync(
      "openssl",
      [
        "req",
        "-x509",
        "-newkey",
        "rsa:2048",
        "-nodes",
        "-days",
        "1",
        "-subj",
        "/CN=127.0.0.1",
        "-keyout",
        "key.pem",
        "-out",
        "cert.pem",
      ],
      { cwd: folder, stdio: "pipe" },
    );
    return {
      key: readFileSync(path.join(folder, "key.pem")),
      cert: readFileSync(path.join(folder, "cert.pem")),
    };
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
}

export default defineConfig({
  preview: {
    https: temporaryCertificate(),
    proxy: {
      "/api": {
        target: "http://127.0.0.1:" + backendPort,
        changeOrigin: true,
        headers: { "X-Forwarded-Proto": "https" },
      },
    },
  },
});
