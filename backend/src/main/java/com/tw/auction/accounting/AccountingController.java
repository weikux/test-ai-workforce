package com.tw.auction.accounting;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

import com.tw.auction.accounting.FiscalCalendar.Period;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AccountingController {
    private final FiscalCalendar calendar;
    private final PeriodClosing closing;
    private final VoucherJournal journal;

    @GetMapping("/company")
    public ResponseEntity<CompanyProfile> company() {
        return calendar.company().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/company")
    public CompanyProfile save(@RequestBody CompanyProfile profile) {
        return calendar.save(profile);
    }

    @PostMapping("/fiscal-years")
    public List<Period> year(@RequestBody YearRequest input) {
        return calendar.createYear(input.year);
    }

    @GetMapping("/periods")
    public List<Period> periods(@RequestParam(required = false) Integer year) {
        return calendar.periods(year);
    }

    @GetMapping("/periods/by-date")
    public Period locate(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return calendar.locate(date);
    }

    @PostMapping("/periods/{id}/check")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void check(@PathVariable int id) {
        closing.check(id);
    }

    @PostMapping("/periods/{id}/close")
    public Period close(@PathVariable int id, @RequestBody(required = false) Confirmation request) {
        return closing.close(id, request != null && request.confirmed);
    }

    @GetMapping("/vouchers")
    public List<Voucher> list(@RequestParam int periodId) {
        return journal.list(periodId);
    }

    @GetMapping("/vouchers/{number}")
    public Voucher detail(@PathVariable String number) {
        return journal.detail(number);
    }

    @PostMapping("/vouchers")
    public Voucher create(@RequestBody Voucher.Input request) {
        return journal.create(request);
    }

    @PutMapping("/vouchers/{number}")
    public Voucher edit(@PathVariable String number, @RequestBody Voucher.Input request) {
        return journal.edit(number, request);
    }

    @PostMapping("/vouchers/{number}/post")
    public Voucher post(@PathVariable String number) {
        return journal.post(number);
    }

    @Data
    public static class YearRequest { private int year; }

    @Data
    public static class Confirmation { private boolean confirmed; }
}
