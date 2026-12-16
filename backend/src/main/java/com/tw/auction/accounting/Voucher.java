package com.tw.auction.accounting;

import lombok.Getter;
import lombok.Setter;
import lombok.Value;

import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static com.tw.auction.foundation.BusinessRule.require;

@Value
public class Voucher {
    String number;
    LocalDate date;
    String description;
    List<Line> lines;
    Status status;
    String createdBy;
    Instant createdAt;
    String postedBy;
    Instant postedAt;

    public enum Status { Draft, Posted }
    public enum Side { DEBIT, CREDIT }

    boolean balanced() {
        return !lines.isEmpty() && lines.stream().map(Line::signed).reduce(BigInteger.ZERO, BigInteger::add).signum() == 0;
    }

    @Getter @Setter
    public static class Input {
        private LocalDate date;
        private String description;
        private List<Line> lines;

        void validate() {
            require(date != null, "Vui lòng nhập ngày chứng từ");
            require(description != null && !description.isBlank() && description.length() <= 1000, "Diễn giải không hợp lệ");
            require(lines != null && !lines.isEmpty(), "Cần ít nhất một dòng");
            for (Line line : lines) {
                require(line != null && line.side != null && line.account != null && !line.account.isBlank()
                        && line.account.length() <= 64, "Thiếu tài khoản hoặc bên Nợ/Có");
                require(line.amount != null && line.amount.matches("[1-9][0-9]{0,29}"), "Số tiền phải là số nguyên dương");
            }
        }
    }

    @Value
    public static class Line {
        String account;
        Side side;
        String amount;

        BigInteger signed() {
            BigInteger value = new BigInteger(amount);
            return side == Side.DEBIT ? value : value.negate();
        }
    }
}
