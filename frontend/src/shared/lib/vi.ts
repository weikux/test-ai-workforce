export function dateText(iso: string) {
  return iso.split("-").reverse().join("/");
}

export function isoDate(value: string) {
  if (!/^\d{2}\/\d{2}\/\d{4}$/.test(value)) return null;
  const iso = value.split("/").reverse().join("-");
  const date = new Date(iso + "T00:00Z");
  return Number.isFinite(date.valueOf()) && date.toISOString().startsWith(iso) ? iso : null;
}

const hanoi = new Intl.DateTimeFormat("en-GB", {
  timeZone: "Asia/Ho_Chi_Minh",
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
  hourCycle: "h23",
});

export function localTime(value: string | Date) {
  return hanoi.format(new Date(value)).replace(", ", " ");
}

export function money(value: string | bigint) {
  return BigInt(value).toLocaleString("vi-VN");
}

export function parseMoney(value: string) {
  if (!/^(?:\d+|\d{1,3}(?:\.\d{3})+)$/.test(value)) return null;
  const amount = BigInt(value.replace(/\./g, ""));
  return amount > 0n ? amount.toString() : null;
}
