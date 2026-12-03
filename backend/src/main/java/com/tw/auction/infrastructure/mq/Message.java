package com.tw.auction.infrastructure.mq;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public abstract class Message<T> {
    protected Long timestamp;
    protected T content;
}
