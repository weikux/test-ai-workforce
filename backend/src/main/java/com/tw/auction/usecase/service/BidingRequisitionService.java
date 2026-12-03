package com.tw.auction.usecase.service;

import com.tw.auction.configration.exception.AuctionExpiredException;
import com.tw.auction.controller.dto.CreateBidingRequisitionRequest;
import com.tw.auction.controller.dto.CreateBidingRequisitionResponse;
import com.tw.auction.controller.dto.GetBidingRequisitionResponse;
import com.tw.auction.usecase.mapper.BidingRequisitionMapper;
import com.tw.auction.infrastructure.constant.BidingRequisitionStatus;
import com.tw.auction.infrastructure.constant.AuctionStatus;
import com.tw.auction.infrastructure.entity.AuctionInvitation;
import com.tw.auction.infrastructure.entity.BidingRequisition;
import com.tw.auction.infrastructure.repository.AuctionInvitationRepository;
import com.tw.auction.infrastructure.repository.BidingRequisitionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.persistence.EntityNotFoundException;

@Service
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class BidingRequisitionService {

    private final BidingRequisitionRepository bidingRequisitionRepository;

    private final AuctionInvitationRepository auctionInvitationRepository;

    private final BidingRequisitionMapper bidingRequisitionMapper;

    public CreateBidingRequisitionResponse create(String userId, String invitationId, CreateBidingRequisitionRequest BidingRequisitionRequest) {
        validateInvitationStatus(invitationId);
        BidingRequisition savedBidingRequisition = bidingRequisitionRepository.save(
                bidingRequisitionMapper.toBidingRequisition(BidingRequisitionRequest, userId, invitationId));
        savedBidingRequisition.setStatus(BidingRequisitionStatus.CREATED);
        return bidingRequisitionMapper.toBidingRequisitionResponse(savedBidingRequisition);
    }

    private void validateInvitationStatus(String invitationId) {
        AuctionInvitation auctionInvitation = auctionInvitationRepository.findById(invitationId).orElseThrow(EntityNotFoundException::new);
        if (AuctionStatus.SOLD.equals(auctionInvitation.getAuctionStatus())) {
            throw new AuctionExpiredException("The auction is expired");
        }
    }

    public GetBidingRequisitionResponse findById(long id) {
        BidingRequisition bidingRequisition = bidingRequisitionRepository.findById(id).orElseThrow(EntityNotFoundException::new);
        return bidingRequisitionMapper.toGetBidingRequisitionResponse(bidingRequisition);
    }
}
