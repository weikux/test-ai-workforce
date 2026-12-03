package com.tw.auction.usecase.service;

import com.tw.auction.controller.dto.CreateAuctionInvitationRequest;
import com.tw.auction.controller.dto.CreateAuctionInvitationResponse;
import com.tw.auction.usecase.mapper.AuctionInvitationMapper;
import com.tw.auction.infrastructure.entity.AuctionInvitation;
import com.tw.auction.infrastructure.repository.AuctionInvitationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class AuctionInvitationService {

    private final AuctionInvitationRepository auctionInvitationRepository;

    private final AuctionInvitationMapper auctionInvitationMapper;

    public CreateAuctionInvitationResponse create(CreateAuctionInvitationRequest auctionInvitationRequest) {
        AuctionInvitation savedAuctionInvitation = auctionInvitationRepository.save(
                auctionInvitationMapper.toAuctionInvitation(auctionInvitationRequest));
        return auctionInvitationMapper.toAuctionInvitationResponse(savedAuctionInvitation);
    }
}
