package com.tw.auction.foundation;

public class BusinessRule extends RuntimeException {
    public BusinessRule(String message) {
        super(message);
    }

    public static void require(boolean allowed, String message) {
        if (!allowed) {
            throw new BusinessRule(message);
        }
    }
}
