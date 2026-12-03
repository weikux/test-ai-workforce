package com.tw.auction.usecase.mapper;

import com.tw.auction.controller.dto.AuctionCommissionRequest;
import com.tw.auction.controller.dto.AuctionCommissionResponse;
import com.tw.auction.controller.dto.AuctionCommissionResponse.AuctionCommissionResponseBuilder;
import com.tw.auction.infrastructure.entity.AuctionCommission;
import com.tw.auction.infrastructure.entity.AuctionCommission.AuctionCommissionBuilder;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2021-06-12T20:51:35+0800",
    comments = "version: 1.3.1.Final, compiler: javac, environment: Java 12.0.2 (AdoptOpenJDK)"
)
@Component
public class AuctionCommissionMapperImpl implements AuctionCommissionMapper {

    @Override
    public AuctionCommission toAuctionCommission(AuctionCommissionRequest auctionCommissionRequest) {
        if ( auctionCommissionRequest == null ) {
            return null;
        }

        AuctionCommissionBuilder auctionCommission = AuctionCommission.builder();

        auctionCommission.userId( auctionCommissionRequest.getUserId() );
        auctionCommission.sellerName( auctionCommissionRequest.getSellerName() );
        auctionCommission.sellerTel( auctionCommissionRequest.getSellerTel() );
        auctionCommission.startingPrice( auctionCommissionRequest.getStartingPrice() );

        return auctionCommission.build();
    }

    @Override
    public AuctionCommissionResponse toAuctionCommissionResponse(AuctionCommission auctionCommission) {
        if ( auctionCommission == null ) {
            return null;
        }

        AuctionCommissionResponseBuilder auctionCommissionResponse = AuctionCommissionResponse.builder();

        auctionCommissionResponse.id( auctionCommission.getId() );
        auctionCommissionResponse.userId( auctionCommission.getUserId() );
        auctionCommissionResponse.sellerName( auctionCommission.getSellerName() );
        auctionCommissionResponse.sellerTel( auctionCommission.getSellerTel() );
        auctionCommissionResponse.startingPrice( auctionCommission.getStartingPrice() );

        return auctionCommissionResponse.build();
    }
}
