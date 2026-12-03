package com.tw.auction.usecase.service;

import com.tw.auction.controller.dto.CreateBidingRequest;
import com.tw.auction.infrastructure.mq.BidMessage;
import com.tw.auction.infrastructure.mq.MessagePublisher;
import com.tw.auction.infrastructure.mq.model.Bid;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import javax.transaction.SystemException;

import static com.tw.auction.infrastructure.mq.MessageTopicConstants.BID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

public class BidServiceTest extends ServiceTestBase {

    @Autowired
    private BidingService bidingService;

    @MockBean
    private MessagePublisher messagePublisher;

    @Captor
    private ArgumentCaptor<BidMessage> bidMessageArgumentCaptor;
    @Captor
    private ArgumentCaptor<String> topicName;

    @Test
    void should_send_message_when_bid_successful() throws SystemException {
        bidingService.bid(
                "userId", "invitationId",  CreateBidingRequest.builder().bidMultiplier(2).build());
        verify(messagePublisher, times(1)).publishAsync(topicName.capture(), bidMessageArgumentCaptor.capture());
        Bid bid = bidMessageArgumentCaptor.getValue().getContent();
        assertThat(topicName.getValue()).isEqualTo(BID);
        assertThat(bid.getBidMultiplier()).isEqualTo(2);
        assertThat(bid.getInvitationId()).isEqualTo("invitationId");
        assertThat(bid.getUserId()).isEqualTo("userId");
    }
}
