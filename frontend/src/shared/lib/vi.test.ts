import { describe, expect, it } from "vitest";
import { dateText, isoDate, localTime, money, parseMoney } from "./vi";

describe("Định dạng kế toán", () => {
  it("test_parses_calendar_day_when_input_is_vietnamese", () => {
    const date = "05/03/2026";
    expect(isoDate(date)).toBe("2026-03-05");
  });
  it("test_formats_correctly_when_date_is_leap_day", () => {
    expect(dateText("2024-02-29")).toBe("29/02/2024");
  });
  it.each(["31/04/2026", "29/02/2025", "01/13/2026", "1/1/2026", "2025-12-01"])(
    "test_rejects_date_when_invalid_%s",
    (value) => {
      expect(isoDate(value)).toBeNull();
    },
  );
  it("test_rolls_over_year_when_utc_timestamp_reaches_midnight_in_hanoi", () => {
    expect(localTime("2026-12-31T17:30:00Z")).toBe("01/01/2027 00:30");
  });
  it("test_preserves_precision_when_amount_exceeds_safe_integer", () => {
    const amount = parseMoney("9.007.199.254.740.993");
    expect(money(amount!)).toBe("9.007.199.254.740.993");
  });
  it.each(["1.000,00", "1.00", "-100", "0", "100.0000", "1 000", "1,5", "1.2.3", ""])(
    "test_rejects_amount_when_invalid_%s",
    (value) => {
      expect(parseMoney(value)).toBeNull();
    },
  );
});
