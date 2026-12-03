package com.tw.auction.controller;

import com.tw.auction.controller.dto.CreateBidingRequest;
import com.tw.auction.usecase.service.BidingService;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.transaction.SystemException;

@RestController
@RequestMapping("/auction-invitations/{invitationId}/biding")
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class BidingController {

    private final BidingService bidingService;

    private static final String TAG = "auction-invitations/biding";

    @ApiOperation(
            value = "Send Biding", tags = TAG)
    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public void bid(@PathVariable String invitationId, @RequestParam String userId,
                    @Validated @RequestBody CreateBidingRequest bidingRequisitionRequest) throws SystemException {
        bidingService.bid(userId, invitationId, bidingRequisitionRequest);
    }

}
