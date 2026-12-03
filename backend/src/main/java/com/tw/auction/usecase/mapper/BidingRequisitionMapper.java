package com.tw.auction.usecase.mapper;

import com.tw.auction.controller.dto.CreateBidingRequisitionRequest;
import com.tw.auction.controller.dto.CreateBidingRequisitionResponse;
import com.tw.auction.controller.dto.GetBidingRequisitionResponse;
import com.tw.auction.infrastructure.entity.BidingRequisition;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface BidingRequisitionMapper {

    CreateBidingRequisitionResponse toBidingRequisitionResponse(BidingRequisition bidingRequisition);

    BidingRequisition toBidingRequisition(CreateBidingRequisitionRequest bidingRequisitionRequest, String userId, String invitationId);

    GetBidingRequisitionResponse toGetBidingRequisitionResponse(BidingRequisition bidingRequisition);
}
