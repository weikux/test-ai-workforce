package com.tw.auction.controller.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class CreateAuctionInvitationResponse {

    private String id;

    private String userId;

    private String sellerName;

    private String auctionItemId;

    private Date startBidingTime;

    private String sellerTel;

    private BigDecimal startingPrice;
}
