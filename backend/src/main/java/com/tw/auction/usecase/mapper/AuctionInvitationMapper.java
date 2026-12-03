package com.tw.auction.usecase.mapper;

import com.tw.auction.controller.dto.CreateAuctionInvitationRequest;
import com.tw.auction.controller.dto.CreateAuctionInvitationResponse;
import com.tw.auction.infrastructure.entity.AuctionInvitation;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AuctionInvitationMapper {

    CreateAuctionInvitationResponse toAuctionInvitationResponse(AuctionInvitation auctionInvitation);

    AuctionInvitation toAuctionInvitation(CreateAuctionInvitationRequest auctionInvitationRequest);

}
