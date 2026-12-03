package com.tw.auction.infrastructure.mq;

import com.tw.auction.infrastructure.mq.model.Bid;

public class BidMessage extends Message<Bid>{

    public BidMessage(Long timestamp, Bid content) {
        super(timestamp, content);
    }
}
