package com.tw.auction.usecase.mapper;

import com.tw.auction.controller.dto.AuctionCommissionRequest;
import com.tw.auction.controller.dto.AuctionCommissionResponse;
import com.tw.auction.infrastructure.entity.AuctionCommission;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AuctionCommissionMapper {

    AuctionCommission toAuctionCommission(AuctionCommissionRequest auctionCommissionRequest);

    AuctionCommissionResponse toAuctionCommissionResponse(AuctionCommission auctionCommission);
}
