package com.tw.auction.usecase.mapper;

import com.tw.auction.controller.dto.CreateBidingRequest;
import com.tw.auction.infrastructure.mq.model.Bid;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface BidMapper {

    Bid toBid(CreateBidingRequest bidingRequest, String userId, String invitationId);

}
