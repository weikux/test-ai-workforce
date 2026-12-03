package com.tw.auction.infrastructure.mq;

import org.springframework.stereotype.Component;

@Component
public class MessagePublisher {

    public void publish(String topicName, Message message) {
        //sendMessage(topicName, message);
    }

    public void publishAsync(String topicName, Message message) {
        //sendMessageAsync(topicName, message);
    }

}
