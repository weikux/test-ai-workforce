package com.tw.auction.controller;

import com.tw.auction.controller.dto.CreateBidingRequisitionRequest;
import com.tw.auction.controller.dto.CreateBidingRequisitionResponse;
import com.tw.auction.controller.dto.GetBidingRequisitionResponse;
import com.tw.auction.usecase.service.BidingRequisitionService;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auction-invitations/{invitationId}/biding-requests")
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class BidingRequisitionController {

    private final BidingRequisitionService bidingRequisitionService;

    private static final String TAG = "auction-invitations/biding-requests";

    @ApiOperation(
            value = "Create Biding Requisition", tags = TAG)
    @PostMapping
    public CreateBidingRequisitionResponse create(@PathVariable String invitationId,
                                                  @RequestParam String userId,
                                                  @Validated @RequestBody CreateBidingRequisitionRequest bidingRequisitionRequest) {
        return bidingRequisitionService.create(userId, invitationId,  bidingRequisitionRequest);
    }

    @ApiOperation(
            value = "Get Biding Requisition by id", tags = TAG)
    @GetMapping("/{bidingRequisitionId}")
    public GetBidingRequisitionResponse findById(@PathVariable Long bidingRequisitionId) {
        return bidingRequisitionService.findById(bidingRequisitionId);
    }
}
