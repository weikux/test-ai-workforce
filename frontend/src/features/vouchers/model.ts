import { parseMoney } from "@/shared/lib";

export interface Entry {
  account: string;
  amount: string;
  side: "DEBIT" | "CREDIT";
}

export interface Voucher {
  number: string;
  date: string;
  description: string;
  status: "Draft" | "Posted";
  lines: Entry[];
  createdBy: string;
  createdAt: string;
  postedBy: string | null;
  postedAt: string | null;
}

export function total(lines: Entry[], side: Entry["side"]) {
  return lines.reduce(
    (sum, line) => sum + (line.side === side ? BigInt(parseMoney(line.amount) ?? "0") : 0n),
    0n,
  );
}

export function draft(side: Entry["side"]): Entry {
  return { account: "", side, amount: "" };
}
