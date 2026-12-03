package com.tw.auction.configration.exception;

import com.netflix.hystrix.exception.HystrixBadRequestException;

public class AuctionExpiredException extends HystrixBadRequestException {

    private static final long serialVersionUID = 6507163132328465353L;

    public AuctionExpiredException(String message) {
        super(message);
    }
}
