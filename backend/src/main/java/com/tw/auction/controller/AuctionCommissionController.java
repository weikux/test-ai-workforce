package com.tw.auction.controller;

import com.tw.auction.controller.dto.AuctionCommissionProposalRequest;
import com.tw.auction.controller.dto.AuctionCommissionProposalResponse;
import com.tw.auction.controller.dto.AuctionCommissionRequest;
import com.tw.auction.controller.dto.AuctionCommissionResponse;
import com.tw.auction.usecase.service.AuctionCommissionService;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auction-commissions")
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class AuctionCommissionController {

    private final AuctionCommissionService auctionCommissionService;

    private static final String TAG = "auction-commissions";

    @ApiOperation(
            value = "Create Auction Commission", tags = TAG)
    @PostMapping
    public AuctionCommissionResponse create(@RequestBody AuctionCommissionRequest auctionCommissionRequest) {
        return auctionCommissionService.create(auctionCommissionRequest);
    }

    @ApiOperation(
            value = "Get Auction Commission by auctionCommissionId", tags = TAG)
    @GetMapping("/{auctionCommissionId}")
    public AuctionCommissionResponse getAuctionCommission(@PathVariable String auctionCommissionId) {
        return null;
    }

    @ApiOperation(
            value = "Create Auction Commission proposal by auctionCommissionId", tags = TAG)
    @GetMapping("/{auctionCommissionId}/proposals")
    public AuctionCommissionProposalResponse createAuctionCommissionProposal(
            @PathVariable String auctionCommissionId,
            @RequestBody AuctionCommissionProposalRequest auctionCommissionRequest) {
        return null;
    }
}
