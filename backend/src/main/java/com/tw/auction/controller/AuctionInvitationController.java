package com.tw.auction.controller;

import com.tw.auction.controller.dto.CreateAuctionInvitationRequest;
import com.tw.auction.controller.dto.CreateAuctionInvitationResponse;
import com.tw.auction.usecase.service.AuctionInvitationService;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auction-invitations")
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class AuctionInvitationController {

    private final AuctionInvitationService auctionInvitationService;

    private static final String TAG = "auction-invitations";

    @ApiOperation(
            value = "Create Auction Invitation", tags = TAG)
    @PostMapping
    public CreateAuctionInvitationResponse create(@RequestBody CreateAuctionInvitationRequest auctionInvitationRequest) {
        return auctionInvitationService.create(auctionInvitationRequest);
    }
}
