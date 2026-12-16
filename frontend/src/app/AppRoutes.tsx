import { Navigate, Route, Routes } from "react-router-dom";
import { LOGIN_PATH } from "@/features/auth";
import { HomePage } from "@/pages/home";
import { LoginPage } from "@/pages/login";
import { RequireAuth } from "./RequireAuth";

export function AppRoutes() {
  return (
    <Routes>
      <Route path={LOGIN_PATH} element={<LoginPage />} />
      <Route path="/set-password" element={<LoginPage />} />
      {["/", "/accounts", "/company", "/periods", "/vouchers", "/audit-records"].map((path) => (
        <Route
          key={path}
          path={path}
          element={
            <RequireAuth>
              <HomePage />
            </RequireAuth>
          }
        />
      ))}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
