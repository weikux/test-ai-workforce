import { useQuery } from "@/shared/api";
import { dateText } from "@/shared/lib";

export interface Period {
  id: number;
  year: number;
  startDate: string;
  endDate: string;
  status: "Open" | "Closed";
  closedBy: string | null;
  closedAt: string | null;
  hashDigest: string | null;
}

export function range(period: Period) {
  return dateText(period.startDate) + " – " + dateText(period.endDate);
}

export function usePeriods() {
  return useQuery<Period[]>("/periods");
}
