package com.tw.auction.usecase.service;

import com.tw.auction.controller.dto.CreateBidingRequest;
import com.tw.auction.usecase.mapper.BidMapper;
import com.tw.auction.infrastructure.mq.BidMessage;
import com.tw.auction.infrastructure.mq.MessagePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.SystemException;

import static com.tw.auction.infrastructure.mq.MessageTopicConstants.BID;

@Service
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class BidingService {

    private final MessagePublisher publisher;
    private final BidMapper bidMapper;

    public void bid(String userId, String invitationId, CreateBidingRequest bidingRequest) throws SystemException {
        try {
            publisher.publishAsync(BID, new BidMessage(System.currentTimeMillis(), bidMapper.toBid(bidingRequest, userId, invitationId)));
        } catch (Exception e) {
            throw new SystemException("bid failed");
        }
    }
}
