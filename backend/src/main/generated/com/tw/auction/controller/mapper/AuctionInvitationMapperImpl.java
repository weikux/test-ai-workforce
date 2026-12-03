package com.tw.auction.usecase.mapper;

import com.tw.auction.controller.dto.CreateAuctionInvitationRequest;
import com.tw.auction.controller.dto.CreateAuctionInvitationResponse;
import com.tw.auction.infrastructure.entity.AuctionInvitation;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2021-06-12T20:51:35+0800",
    comments = "version: 1.3.1.Final, compiler: javac, environment: Java 12.0.2 (AdoptOpenJDK)"
)
@Component
public class AuctionInvitationMapperImpl implements AuctionInvitationMapper {

    @Override
    public CreateAuctionInvitationResponse toAuctionInvitationResponse(AuctionInvitation auctionInvitation) {
        if ( auctionInvitation == null ) {
            return null;
        }

        CreateAuctionInvitationResponse createAuctionInvitationResponse = new CreateAuctionInvitationResponse();

        createAuctionInvitationResponse.setId( auctionInvitation.getId() );
        createAuctionInvitationResponse.setUserId( auctionInvitation.getUserId() );
        createAuctionInvitationResponse.setSellerName( auctionInvitation.getSellerName() );
        createAuctionInvitationResponse.setAuctionItemId( auctionInvitation.getAuctionItemId() );
        createAuctionInvitationResponse.setStartBidingTime( auctionInvitation.getStartBidingTime() );
        createAuctionInvitationResponse.setSellerTel( auctionInvitation.getSellerTel() );
        createAuctionInvitationResponse.setStartingPrice( auctionInvitation.getStartingPrice() );

        return createAuctionInvitationResponse;
    }

    @Override
    public AuctionInvitation toAuctionInvitation(CreateAuctionInvitationRequest auctionInvitationRequest) {
        if ( auctionInvitationRequest == null ) {
            return null;
        }

        AuctionInvitation auctionInvitation = new AuctionInvitation();

        auctionInvitation.setId( auctionInvitationRequest.getId() );
        auctionInvitation.setUserId( auctionInvitationRequest.getUserId() );
        auctionInvitation.setSellerName( auctionInvitationRequest.getSellerName() );
        auctionInvitation.setAuctionItemId( auctionInvitationRequest.getAuctionItemId() );
        auctionInvitation.setStartBidingTime( auctionInvitationRequest.getStartBidingTime() );
        auctionInvitation.setSellerTel( auctionInvitationRequest.getSellerTel() );
        auctionInvitation.setStartingPrice( auctionInvitationRequest.getStartingPrice() );

        return auctionInvitation;
    }
}
