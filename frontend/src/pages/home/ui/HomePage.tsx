/** 脚手架示例首页：验证路由与样式管线可跑通 */
export function HomePage() {
  return (
    <main className="mx-auto flex min-h-screen max-w-3xl flex-col justify-center gap-4 px-6 py-16">
      <p className="text-sm font-medium tracking-wide text-slate-500">
        test-ai-workforce
      </p>
      <h1 className="text-4xl font-semibold tracking-tight text-slate-900">
        前端脚手架已就绪
      </h1>
      <p className="max-w-xl text-base leading-7 text-slate-600">
        基于 Vite、React 19、TypeScript 与 Tailwind 4，目录按 FSD 约定拆分。
        开发代理默认将 <code className="rounded bg-slate-200 px-1">/api</code>{" "}
        与 <code className="rounded bg-slate-200 px-1">/ws</code> 转到本地 8080。
      </p>
    </main>
  );
}
