export const roles = {
  ADMIN: "Quản trị viên",
  ACCOUNTANT: "Kế toán",
  CHIEF_ACCOUNTANT: "Kế toán trưởng",
  CFO: "Giám đốc tài chính",
} as const;

export type Role = keyof typeof roles;

export interface Account {
  id: string;
  email: string;
  displayName: string;
  role: Role;
  enabled: boolean;
}

export const denied = "Bạn không có quyền thực hiện thao tác này.";
